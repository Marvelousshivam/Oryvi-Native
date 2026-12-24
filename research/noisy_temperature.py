"""Can ordinary noise fool the temperature rule in Signs.kt? Made-up readings only."""
import numpy as np
r=np.random.default_rng(11)
def rise(d,t):
    for i in range(6,len(t)-2):
        b=t[i-6:i];h=t[i:i+3]
        if d[i+2]-d[i-6]>11: continue
        if min(h)>max(b) and h[2]>=max(b)+.2-1e-9: return d[i]
print("noise size skip | ovulating: seen%  err mean sd  |err|>3 days% | no ovulation: false%")
for noise in (.06,.1,.15):
  for size in (.2,.3,.4):
    for skip in (.05,.25):
      e=[];n=0;f=0;N=4000
      for _ in range(N):
        ov=int(np.clip(r.normal(16,3.5),9,35)); L=ov+int(np.clip(r.normal(13,2),8,18))
        D=np.arange(6,L+1); lag=r.normal(2.0,1.2); up=np.clip((D-ov-lag+1.5)/2,0,1)*size
        # slow drift within the cycle as well as daily noise
        base=36.4+np.cumsum(r.normal(0,.02,len(D)))
        fev=np.where(r.random(len(D))<.02,r.uniform(.3,1.2,len(D)),0)
        k=r.random(len(D))>skip
        t=np.round(base+up+r.normal(0,noise,len(D))+fev,2); x=rise(D[k],list(t[k]))
        if x: n+=1; e.append(x-2-ov)
        t2=np.round(base+r.normal(0,noise,len(D))+fev,2)
        D2=np.arange(6,46);b2=36.4+np.cumsum(r.normal(0,.02,40));t2=np.round(b2+r.normal(0,noise,40)+np.where(r.random(40)<.02,.6,0),2);k2=r.random(40)>skip
        f+=rise(D2[k2],list(t2[k2])) is not None
      e=np.array(e); print(noise,size,skip,"|",f"{n/N:.0%} {e.mean():+.1f} {e.std():.1f} {np.mean(abs(e)>3):.0%} | {f/N:.0%}")
