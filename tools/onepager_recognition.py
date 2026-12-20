"""Host regression implementation of the Android OnePager algorithm (OpenCV).
PDF geometry is in assets/onepager_profile.json. No OCR; no network requests.
"""
from pathlib import Path
import json
import cv2
import numpy as np

ASSETS = Path(__file__).resolve().parents[1] / 'app/src/main/assets'
PROFILE = json.loads((ASSETS / 'onepager_profile.json').read_text())


def normalize_light(photo):
    small = cv2.resize(photo, None, fx=.25, fy=.25, interpolation=cv2.INTER_AREA)
    paper = cv2.morphologyEx(small, cv2.MORPH_CLOSE, np.ones((13, 13), np.uint8))
    paper = cv2.GaussianBlur(paper, (15, 15), 0)
    background = cv2.resize(paper, photo.shape[::-1])
    return cv2.divide(photo, np.maximum(background, 48), scale=245)


def flatten_page(image, template, match_shift):
    # Cell centres line up with OpenCV resize's half-pixel convention.
    h, w = image.shape
    rows, cols = 21, 15
    raw = {}
    for i in range(1, rows-1):
        for j in range(1, cols-1):
            x, y = int((j+.5)*w/cols), int((i+.5)*h/rows)
            if template[y-44:y+44, x-44:x+44].min() > 200:
                continue
            shift, score = match_shift(image, (x-44, y-44, 88, 88), 24, 19)
            if score >= .48 and abs(shift[0]) < 24 and abs(shift[1]) < 19:
                raw[i, j] = shift
    grid = np.zeros((rows, cols, 2), np.float32)
    for i in range(1, rows-1):
        for j in range(1, cols-1):
            nearby = [raw[r, c] for r in range(i-1, i+2) for c in range(j-1, j+2)
                      if (r, c) in raw]
            if len(nearby) < 3:
                continue
            median = np.sort(nearby, axis=0)[len(nearby)//2]
            good = [v for v in nearby if np.max(abs(v-median)) <= 6]
            if len(good) >= 3:
                if (i, j) in raw and np.max(abs(raw[i, j]-median)) <= 6:
                    good.extend([raw[i, j]]*4)
                grid[i, j] = np.mean(good, axis=0)
    if np.max(abs(grid)) < 1:
        return image
    mapping = cv2.resize(grid, (w, h))
    mapping[:, :, 0] += np.arange(w)
    mapping[:, :, 1] += np.arange(h)[:, None]
    candidate = cv2.remap(image, mapping, None, cv2.INTER_LINEAR, borderValue=255)
    return candidate if cv2.norm(candidate, template, cv2.NORM_L1) < cv2.norm(image, template, cv2.NORM_L1) else image


def analyze(image):
    template = cv2.imread(str(ASSETS / 'onepager_template.png'), cv2.IMREAD_GRAYSCALE)
    photo = cv2.cvtColor(image, cv2.COLOR_BGR2GRAY) if image.ndim == 3 else image
    photo = normalize_light(photo)
    orb = cv2.ORB_create(4500)
    rk, rd = orb.detectAndCompute(template, None)
    pk, pd = orb.detectAndCompute(photo, None)
    if pd is None:
        raise ValueError('No printed features')
    pairs = cv2.BFMatcher(cv2.NORM_HAMMING).knnMatch(rd, pd, k=2)
    good = [p[0] for p in pairs if len(p) == 2 and p[0].distance < .72*p[1].distance]
    if len(good) < 30:
        raise ValueError('Not enough visual matches')
    h, mask = cv2.findHomography(np.float32([pk[m.trainIdx].pt for m in good]),
                                 np.float32([rk[m.queryIdx].pt for m in good]), cv2.RANSAC, 4)
    if h is None or mask.sum() < 30 or mask.mean() < .25:
        raise ValueError('Uncertain registration')
    size = (template.shape[1], template.shape[0])
    coarse = cv2.warpPerspective(photo, h, size, borderValue=255)

    def match_shift(image, rect, sx, sy):
        x, y, width, height = rect
        patch = template[y:y+height, x:x+width]
        search = image[y-sy:y+height+sy, x-sx:x+width+sx]
        _, score, _, point = cv2.minMaxLoc(cv2.matchTemplate(search, patch, cv2.TM_CCOEFF_NORMED))
        return np.array(point)-np.array([sx, sy]), score

    markers = np.float32(PROFILE['markers'])*3
    found, scores = [], []
    for r, target in zip(PROFILE['markerRects'], markers):
        x0, y0, x1, y1 = np.round(np.array(r)*3).astype(int)
        shift, score = match_shift(coarse, (x0-12, y0-12, x1-x0+24, y1-y0+24), 24, 24)
        if score < .65:
            raise ValueError('Missing L mark')
        found.append(target+shift)
        scores.append(score)
    correction = cv2.getPerspectiveTransform(np.float32(found), markers)
    aligned = cv2.warpPerspective(photo, correction @ h, size, borderValue=255)
    aligned = flatten_page(aligned, template, match_shift)
    binary = cv2.adaptiveThreshold(aligned, 255, cv2.ADAPTIVE_THRESH_GAUSSIAN_C,
                                  cv2.THRESH_BINARY_INV, 41, 12)
    overlay = cv2.cvtColor(aligned, cv2.COLOR_GRAY2BGR)

    def fill(x, y, radius):
        return np.mean([binary[y+dy, x+dx] > 0 for dy in range(-radius, radius+1)
                        for dx in range(-radius, radius+1) if dx*dx+dy*dy <= radius*radius])
    if fill(round(20.8356*3), round(20.726*3), 3) <= .45:
        raise ValueError('Missing top-left orientation dot')
    values = [[None]*7 for _ in range(4)]
    frame_scores = []
    for d, row in enumerate(PROFILE['sliders']):
        for m, rect in enumerate(row):
            x0, y0, x1, y1 = np.round(np.array(rect)*3).astype(int)
            (dx, dy), score = match_shift(aligned, (x0, y0-3, x1-x0, y1-y0+33), 12, 18)
            frame_scores.append(score)
            if score < .45:
                continue
            x0, y0, x1, y1 = x0+dx, y0+dy, x1+dx, y1+dy
            left, top = x0-22, y0-22
            roi = binary[top:y1+23, left:x1+23]
            kernel = cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (5, 5))
            cleaned = cv2.morphologyEx(roi, cv2.MORPH_OPEN, kernel,
                                       borderType=cv2.BORDER_CONSTANT, borderValue=0)
            n, labels, stats, centers = cv2.connectedComponentsWithStats(cleaned)
            candidates = []
            for i in range(1, n):
                x, y, width, height, area = stats[i]
                cx, cy = centers[i] + (left, top)
                if ((height <= 7 and min(abs(cy-y0), abs(cy-y1)) <= 4) or
                        (width <= 7 and min(abs(cx-x0), abs(cx-x1)) <= 4)):
                    continue
                if (12 <= area <= roi.size*.3 and 5 <= width <= 36 and 5 <= height <= 36
                        and .35 <= width/height <= 2.8 and x0-3 <= cx <= x1+3 and y0-3 <= cy <= y1+3):
                    candidates.append(i)
            if len(candidates) == 1:
                x, y, width, height, _ = stats[candidates[0]]
                if x <= 0 or y <= 0 or x+width >= roi.shape[1] or y+height >= roi.shape[0]:
                    continue
                point = centers[candidates[0]]+np.array([left, top])
                value = float(np.clip(10*(point[0]-x0)/(x1-x0), 0, 10))
                values[m][d] = round(value, 2)
                cv2.circle(overlay, tuple(np.round(point).astype(int)), 12, (70, 145, 30), 2)
                cv2.putText(overlay, f'{value:.1f}', (int(x0+5), int(y0-5)), cv2.FONT_HERSHEY_SIMPLEX, .45, (70, 115, 25), 1)
            elif len(candidates) > 1:
                for i in candidates:
                    point = centers[i]+np.array([left, top])
                    cv2.circle(overlay, tuple(np.round(point).astype(int)), 12, (0, 130, 225), 2)
    if sum(s >= .45 for s in frame_scores) < 22:
        raise ValueError('Wrong slider layout')
    factors = []
    for d, x in enumerate(PROFILE['factorX']):
        bits = 0
        for f, y in enumerate(PROFILE['factorY']):
            cx, cy = round(x*3), round(y*3)
            if fill(cx, cy, 7) >= .5:
                bits |= 1 << f
                cv2.circle(overlay, (cx, cy), 15, (70, 145, 30), 2)
        factors.append(bits)
    return {'values': values, 'factors': factors, 'markerScores': scores, 'frameScores': frame_scores}, overlay


if __name__ == '__main__':
    import argparse
    parser = argparse.ArgumentParser()
    parser.add_argument('image')
    parser.add_argument('--overlay', default='onepager-recognized.jpg')
    args = parser.parse_args()
    result, overlay = analyze(cv2.imread(args.image))
    cv2.imwrite(args.overlay, overlay)
    print(json.dumps(result, indent=2))
