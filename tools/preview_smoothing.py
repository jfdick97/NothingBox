"""Synthetic visual QA, approximating Compose plot dimensions/colors (not a device screenshot).
Run: python tools/preview_smoothing.py. Python math mirrors BinomialSmoothing.kt;
JVM tests exercise the production Kotlin implementation independently.
"""
from pathlib import Path
from math import comb, floor, sqrt
import numpy as np
import matplotlib
matplotlib.use('Agg')
import matplotlib.pyplot as plt
from matplotlib import font_manager

def smooth(values, width, extend):
    good = sorted(k for k, v in values.items() if v is not None and np.isfinite(v))
    if not good:
        return []
    first, last = good[0], good[-1]
    weights = [comb(width-1, i) for i in range(width)]
    centers = {d + (0.5 if width % 2 == 0 else 0) for d in good}
    centers = {c for c in centers if first <= c <= last}
    if extend:
        centers |= {first, last}
    points = []
    for c in sorted(centers):
        left = floor(c - (width-1)/2)
        frac = c - (width-1)/2 - left
        taps = {}
        for i, w in enumerate(weights):
            taps[left+i] = taps.get(left+i, 0) + w*(1-frac)
            if frac:
                taps[left+i+1] = taps.get(left+i+1, 0) + w*frac
        pairs = []
        valid = True
        for d, w in taps.items():
            if d < first or d > last:
                if extend:
                    continue
                valid = False
                break
            v = values.get(d)
            if v is None or not np.isfinite(v):
                valid = False
                break
            pairs.append((w, v))
        if valid and pairs:
            total = sum(w for w,v in pairs)
            mean = sum(w*v for w,v in pairs)/total
            sd = sqrt(sum(w*(v-mean)**2 for w,v in pairs)/total)
            points.append((c,mean,sd))
    return points

def runs(points):
    result=[]
    for p in points:
        if not result or p[0]-result[-1][-1][0]>1.000001:
            result.append([])
        result[-1].append(p)
    return result

def main():
    try:
        font_manager.findfont('Arial', fallback_to_default=False)
        font='Arial'
    except ValueError:
        font='DejaVu Sans'
        print('Arial unavailable; preview uses DejaVu Sans.')
    rng=np.random.default_rng(42)
    rows=[
        ('14 Tage · schwankend', 14, np.clip(5+1.6*np.sin(np.arange(28)/3)+rng.normal(0,.6,28),0,10)),
        ('14 Tage · steigender Verlauf',14,np.clip(np.linspace(1,9,28)+rng.normal(0,.6,28),0,10)),
        ('14 Tage · Datenlücke',14,np.clip(5+np.sin(np.arange(28)/2)+rng.normal(0,.7,28),0,10)),
        ('14 Tage · 90 Tageswerte',14,np.clip(5+2*np.sin(np.arange(90)/8)+rng.normal(0,1.1,90),0,10))]
    dpi=120
    with plt.rc_context({'font.family':font,'font.size':8,'xtick.direction':'in','ytick.direction':'in','xtick.top':True,'ytick.right':True}):
        fig,axes=plt.subplots(4,3,figsize=(10,7.8),dpi=dpi,layout='constrained')
        fig.patch.set_facecolor('#FAF8F3')
        for row,(label,width,series) in enumerate(rows):
            values=dict(enumerate(series))
            if row==2:
                values[13]=None
            for col in range(3):
                dark=col==2
                ax=axes[row,col]
                bg='#19252F' if dark else '#FFFFFF'
                fg='#E4EAF0' if dark else '#263F4A'
                color=('#99BEDD' if dark else '#547C9D') if row!=1 else ('#C8A2E8' if dark else '#7952A3')
                grid='#405260' if dark else '#CCD5CE'
                ax.set_facecolor(bg)
                for spine in ax.spines.values():spine.set_color(grid)
                ax.tick_params(colors=fg,top=True,right=True)
                ax.set_ylim(0,10);ax.set_xlim(0,len(series)-1)
                ax.set_yticks([0,5,10]);ax.set_xticks([0,len(series)-1])
                ax.grid(axis='y',color=grid,linewidth=.6)
                for run in runs(smooth(values,width,extend=col!=0)):
                    x,m,sd=np.array(run).T
                    ax.fill_between(x,m-sd,m+sd,color=color,alpha=.16,linewidth=0)
                    line,=ax.plot(x,m,color=color,linewidth=72/dpi)
                    line.set_dashes([3*72/dpi,3*72/dpi])
                raw=[(d,v) for d,v in values.items() if v is not None]
                for run in runs(raw):
                    x,y=np.array(run).T
                    ax.plot(x,y,color=color,alpha=.35,linewidth=72/dpi)
                x,y=np.array(raw).T
                ax.scatter(x,y,s=(2*(3 if col==0 else 2)*72/dpi)**2,color=color,linewidths=0,zorder=4)
                ax.set_title(label,color=fg,fontsize=8,pad=5)
                ax.set_xlabel('Tag',color=fg,labelpad=1)
        for col,title in enumerate(['Bisher · Radius 3 dp','Neu · Radius 2 dp','Neu · Dunkelmodus']):
            axes[0,col].text(.5,1.38,title,transform=axes[0,col].transAxes,ha='center',color=('#E4EAF0' if col==2 else '#263F4A'),fontsize=10)
        # Surround dark axes/labels with a dark card, as in the actual app.
        from matplotlib.patches import Rectangle
        fig.canvas.draw()
        renderer=fig.canvas.get_renderer()
        for ax in axes[:,2]:
            box=ax.get_tightbbox(renderer).transformed(fig.transFigure.inverted())
            fig.add_artist(Rectangle((box.x0-.005,box.y0-.005),box.width+.01,box.height+.01,
                transform=fig.transFigure,facecolor='#19252F',edgecolor='none',zorder=-1))
        out=Path(__file__).resolve().parents[1]/'docs/smoothing-preview.png'
        fig.savefig(out,dpi=dpi)
        print(out)

if __name__=='__main__':main()
