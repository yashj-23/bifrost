package com.yashj.bifrost.ui.eclipse

import android.graphics.RuntimeShader
import androidx.annotation.RequiresApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color

/**
 * The F1 hold animation (Yash's pick, N8 round 4) as AGSL: the photo goes dark, a colour-fringed corona grows
 * (stronger top-right), the diamond ring flares top-right with a long film streak and hexagon reflections, soft
 * bokeh drifts up, one light wave rolls out at the flare, fine grain; then the note's glow blooms from the bead.
 * Ported from design/boards/n8/note-4.html (mode 11). Units are dp: p = fragCoord / D.
 */
const val ECLIPSE_AGSL = """
uniform float2 R; uniform float D; uniform float2 S;
uniform float T; uniform float M; uniform float K; uniform float TM;
uniform float2 C; uniform float PR;
uniform float3 C1; uniform float3 C2; uniform float3 C3;
uniform float4 NB;
uniform float GRAIN; uniform float DUST; uniform float GHOSTS;

float h(float2 p){return fract(sin(dot(p,float2(127.1,311.7)))*43758.5453);}
float n(float2 p){float2 i=floor(p);float2 f=fract(p);f=f*f*(3.-2.*f);return mix(mix(h(i),h(i+float2(1,0)),f.x),mix(h(i+float2(0,1)),h(i+1.),f.x),f.y);}
float fbm(float2 p){float v=0.;float a=.5;for(int i=0;i<5;i++){v+=a*n(p);p=p*2.03+float2(1.7,9.2);a*=.5;}return v;}
float sdB(float2 p,float2 b,float r){float2 q=abs(p)-b+r;return length(max(q,0.))+min(max(q.x,q.y),0.)-r;}
float sdHex(float2 p,float r){float3 k=float3(-.866025404,.5,.577350269);p=abs(p);p-=2.*min(dot(k.xy,p),0.)*k.xy;p-=float2(clamp(p.x,-k.z*r,k.z*r),r);return length(p)*sign(p.y);}
float ez(float x){x=clamp(x,0.,1.);return x<.5?4.*x*x*x:1.-pow(-2.*x+2.,3.)/2.;}
float ss(float a,float b,float x){return smoothstep(a,b,x);}
float2 rot(float a,float2 v){float c=cos(a);float s=sin(a);return float2(c*v.x+s*v.y,-s*v.x+c*v.y);}
float3 dust(float2 p,float2 o,float sp,float3 c){float3 acc=float3(0.);for(int i=0;i<30;i++){float fi=float(i);float2 r=float2(h(float2(fi,1.)),h(float2(fi,2.)))*2.-1.;float th=h(float2(fi,3.));float vis=ss(th*.7,th*.7+.15,T);
 float2 q=o+r*sp*float2(1.4,1.)+float2(sin(TM*.5+fi),cos(TM*.4+fi*1.3))*9.;float d=length(p-q);float s=.7+1.3*h(float2(fi,4.));float tw=.55+.45*sin(TM*(2.+3.*th)+fi);acc+=c*vis*tw*exp(-d*d/(s*s));}return acc;}
float3 corona(float2 p,float g,float k){float2 d=p-C;float r=length(d)*k;float ang=atan(d.y,d.x);float rr=max(r-PR,0.);float sp=10.+150.*ss(.1,.85,T);
 float f=fbm(float2(ang*5.+TM*.05,rr*.015-TM*.22));float rays=f*f*2.2;float asym=1.+.75*cos(ang+.9);float co=exp(-rr/sp)*(.5+rays)*asym*g*step(PR,r);
 float3 cc=mix(float3(1.),mix(C1,C2,ss(0.,sp,rr)),ss(0.,18.,rr));return cc*co*.9;}
float rim(float2 p,float rad){return exp(-abs(length(p-C)-rad)/1.6);}
float3 bead(float2 p,float2 bp,float st){float bs=ss(st,st+.35,T);float bd=length(p-bp);float b=exp(-bd*bd/(10.+260.*bs))*ss(st,st+.14,T);
 float fx=(exp(-abs(p.y-bp.y)*.45)*exp(-abs(p.x-bp.x)/(30.+90.*bs))+exp(-abs(p.x-bp.x)*.6)*exp(-abs(p.y-bp.y)/(20.+50.*bs))*.6)*.5*ss(st+.04,st+.27,T);return float3(1.)*(b+fx);}
float3 chroma(float2 p,float g){return float3(corona(p,g,1.).r,corona(p,g,1.02).g,corona(p,g,1.045).b)*1.1;}
float3 optics(float2 p,float2 bp,float st){float an=exp(-abs(p.y-bp.y)/1.8)*exp(-abs(p.x-bp.x)/260.)*ss(st,st+.25,T)*.9;float3 L=float3(.55,.75,1.)*an+float3(.6,.8,1.)*exp(-abs(p.y-bp.y)/9.)*exp(-abs(p.x-bp.x)/120.)*.2*ss(st,st+.25,T);
 if(GHOSTS>.5){float2 sc=S*.5+float2(0.,70.);for(int k=0;k<5;k++){float fk=float(k);float2 gp=bp+(sc-bp)*(.3*fk+.25);float sd=sdHex(rot(.3,p-gp),6.+5.*fk);L+=mix(C2,C3,fk/4.)*(ss(1.,-1.,sd)*.06+exp(-abs(sd)/1.2)*.07)*ss(st+.04,st+.28,T);}}return L;}
float4 note(float2 p,float2 o,float r0){float m=ez(M);float2 c=mix(o,NB.xy,m);float2 hb=mix(float2(r0),NB.zw,m);float mn=min(hb.x,hb.y);float rr=mix(mn,30.,ss(.35,1.,m));
 float wob=(fbm((p-c)*.03+TM*.4)-.5)*14.*(1.-ss(.6,1.,m));float d=sdB(p-c,hb,rr)+wob;float soft=mix(14.,2.,ss(.5,1.,m));
 float fill=ss(soft,-soft,d)*ss(0.,.12,M);float halo=exp(-max(d,0.)/22.)*.55*ss(0.,.15,M);float inner=exp(-max(-d,0.)/18.)*fill;
 float3 col=float3(.05,.05,.075)*fill+mix(C1,float3(1.),.25)*(inner*.55+halo*.6);float a=max(fill,halo);float k=1.-ss(.8,1.,M);return float4(col*k,a*k);}
float3 bokeh(float2 p){float3 L=float3(0.);for(int i=0;i<14;i++){float fi=float(i);float z=h(float2(fi,40.));float2 q=float2(h(float2(fi,41.))*S.x+sin(TM*.3+fi)*10.,mod(h(float2(fi,42.))*S.y-TM*(5.+9.*z),S.y+80.)-40.);
 float rad=6.+17.*z;float d=length(p-q);float disc=ss(rad,rad-2.-4.*z,d)*.55+exp(-abs(d-rad)/1.4)*.45;L+=mix(C1,C2,h(float2(fi,43.)))*disc*(.09+.09*z);}return L*ss(.12,.5,T);}
float3 shock(float2 p,float2 bp,float st){float a=ss(st,st+.4,T);float d=length(p-bp);float R0=a*430.;float w=30.+260.*a;
 float3 c=float3(exp(-(d-R0)*(d-R0)/w),exp(-(d-R0*1.015)*(d-R0*1.015)/w),exp(-(d-R0*1.03)*(d-R0*1.03)/w));return mix(float3(.75,.85,1.),C1,.25)*c*(1.-a)*.4*step(.001,a);}

half4 main(float2 fc){
 float2 p=fc/D;float3 L=float3(0.);float dk=0.;float2 bp=C+PR*float2(cos(-.95),sin(-.95));
 float ecl=ss(0.,.35,T);dk=max(dk,ss(PR+1.,PR-1.,length(p-C))*ecl*.94);
 L+=chroma(p,ss(.05,.4,T))+float3(1.)*rim(p,PR)*ecl*.8+bead(p,bp,.58)+optics(p,bp,.62);
 if(DUST>.5){L+=dust(p,C+float2(10.,-20.),60.+130.*ss(.1,.8,T),mix(C1,float3(1.),.7));}
 float vg=length((p-S*.5)/S);dk=max(dk,ss(.45,.85,vg)*.5*ss(.1,.5,T));
 L+=bokeh(p)+shock(p,bp,.6);
 if(GRAIN>.5){L*=1.+(h(p+fract(TM*7.))-.5)*.07;}
 float4 nt=note(p,bp,6.);float al=clamp(max(dk,max(L.r,max(L.g,L.b))),0.,1.);
 return half4(half3(nt.rgb+L*K*(1.-nt.a)),half(nt.a+al*K*(1.-nt.a)));
}
"""

/** Effects that can be switched off if the phone is slow, in Yash's trim order: grain, then dust, then ghosts. */
data class EclipseTrim(val grain: Boolean = true, val dust: Boolean = true, val ghosts: Boolean = true)

/** One frame's inputs. Sizes in px of the canvas drawn into; [center] in px; [noteBox] = centre x, y, half w, h in dp. */
class EclipseFrame(
    val width: Float, val height: Float, val density: Float, val t: Float, val m: Float, val timeS: Float, val center: Offset,
    val photoRadiusDp: Float, val color: Color, val noteBox: FloatArray, val trim: EclipseTrim = EclipseTrim(),
)

@RequiresApi(33)
fun RuntimeShader.setEclipse(f: EclipseFrame) {
    val (c2, c3) = EclipseTiming.companions(f.color)
    setFloatUniform("R", f.width, f.height)
    setFloatUniform("D", f.density)
    setFloatUniform("S", f.width / f.density, f.height / f.density)
    setFloatUniform("T", f.t)
    setFloatUniform("M", f.m)
    setFloatUniform("K", EclipseTiming.backdrop(f.m, f.timeS))
    setFloatUniform("TM", f.timeS)
    setFloatUniform("C", f.center.x / f.density, f.center.y / f.density)
    setFloatUniform("PR", f.photoRadiusDp)
    setFloatUniform("C1", f.color.red, f.color.green, f.color.blue)
    setFloatUniform("C2", c2.red, c2.green, c2.blue)
    setFloatUniform("C3", c3.red, c3.green, c3.blue)
    setFloatUniform("NB", f.noteBox[0], f.noteBox[1], f.noteBox[2], f.noteBox[3])
    setFloatUniform("GRAIN", if (f.trim.grain) 1f else 0f)
    setFloatUniform("DUST", if (f.trim.dust) 1f else 0f)
    setFloatUniform("GHOSTS", if (f.trim.ghosts) 1f else 0f)
}
