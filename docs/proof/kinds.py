"""The mixture of three kinds of person, written separately from the app so the two can be compared (PredictionTest)."""
import numpy as np
def b(h,m0=29.3,t=None,tau=3.7,nu=2,s0=2.5,keep=.85,trust=None):
    pr=1/tau**2+(1/9 if t else 0); v=1/pr; m=v*(m0/tau**2+(t/9 if t else 0)); n=len(h)
    if n==0: return m,np.sqrt(s0*s0+v),nu
    h=np.array(h,float); med=np.median(h); mad=1.4826*np.median(abs(h-med)); lim=2.5*np.sqrt((nu*s0*s0+n*mad*mad)/(nu+n)); u=h if n<3 else h.clip(med-lim,med+lim)
    w=keep**np.arange(n-1,-1,-1)*(1 if trust is None else np.array(trust)); c=w.sum(); mean=(u*w).sum()/c; f=nu+max(c,1)-1; s2=(nu*s0*s0+((w*(h-mean)**2).sum() if n>1 else 0))/f; P=1/(1/v+c/s2)
    return P*(m/v+c*mean/s2),np.sqrt(s2+P),f
D=np.arange(15,91)
def curve(f): p=(1+((D-f[0])/f[1])**2/f[2])**(-(f[2]+1)/2); return p/p.sum()
def predict(h,trust,S,kinds,m0,t):
    """Everything known after the cycles in h: the fits, how much each is believed, and the chance of each length."""
    fs=[b(h[-24:],m0,t,*k[1:],trust=trust[-24:]) for k in kinds]; lw=np.log([k[0] for k in kinds])+sum(S[-24:],np.zeros(len(kinds))); w=np.exp(lw-lw.max()); w/=w.sum()
    return fs,w,sum(a*curve(f) for a,f in zip(w,fs))
def two_cycles(gap,fs,w,mix):
    """Chance that a gap is two cycles with a forgotten period between them."""
    if gap<1.4*sum(a*f[0] for a,f in zip(w,fs)): return 0.
    one=.95*mix[gap-15]; two=.05*sum(mix[a-15]*mix[gap-a-15] for a in range(15,gap-14)); return two/(one+two)
def show(h,kinds,m0=29.3,t=None):
    S=[]; trust=[]
    for i,x in enumerate(h):
        fs,w,mix=predict(h[:i],trust,S,kinds,m0,t); sure=1-two_cycles(x,fs,w,mix); S.append(sure*np.log([curve(f)[x-15]+1e-4 for f in fs])); trust.append(sure)
    fs,w,mix=predict(h,trust,S,kinds,m0,t); c=mix.cumsum(); q=lambda s:int(D[(c>=s-1e-12).argmax()])
    print(h,'trust',np.round(trust,4).tolist(),'q10/50/90',q(.1),q(.5),q(.9),'p28 %.8f'%mix[13])
A=[(p*q,t,n,z,k) for q,k in ((.6,.93),(.4,.5)) for p,t,n,z in ((.35,3,6,1.3),(.36,3,6,2.8),(.29,5,6,8))]; V=[(.2,4,6,3,.93),(.4,5,6,6,.93),(.4,5,6,10,.93)]
if __name__=='__main__':
    show([],A); show([28,29,28,27,28],A); show([24,41,30,47,27],A); show([31,27,33],A,t=30); show([25,44,31],V,t=34); show([28]*13+[40],A); show([26,27,28,29,30,31,32,33,34,35],A); show([28,30]*14+[36],A); show([28,29,28,46,28],A); show([28,29,28,57],A)
