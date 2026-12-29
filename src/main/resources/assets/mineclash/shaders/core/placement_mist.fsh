#version 150
uniform sampler2D Mask;
uniform sampler2D ShapeDepth;
uniform mat4 InverseClip;
uniform vec3 Origin;
uniform vec2 Size;
uniform float Time;
uniform float Blocked;
in vec2 uv;
out vec4 fragColor;

float hash3(vec3 p) {
    p=fract(p*.1031); p+=dot(p,p.zyx+33.33);
    return fract((p.x+p.y)*p.z);
}
float field(vec3 p) {
    vec3 i=floor(p), f=fract(p);
    f=f*f*(3.-2.*f);
    vec2 a=mix(vec2(hash3(i),hash3(i+vec3(0,0,1))),vec2(hash3(i+vec3(1,0,0)),hash3(i+vec3(1,0,1))),f.x);
    vec2 b=mix(vec2(hash3(i+vec3(0,1,0)),hash3(i+vec3(0,1,1))),vec2(hash3(i+vec3(1,1,0)),hash3(i+vec3(1))),f.x);
    return mix(mix(a,b,f.y).x,mix(a,b,f.y).y,f.z);
}
float mist(vec3 p) {
    // Slow large rolls under finer upward-curling fronts. Positions follow the
    // surface in world space rather than sliding over the camera viewport.
    float t=Time;
    vec3 flow=vec3(.12*sin(p.y*2.+t*.83),-.42*t,.18*sin(t*.36+p.y));
    float curl=field(p*2.1+flow+vec3(t*.21,0,0));
    p+=vec3(curl*.32,0.,-.17*curl);
    float low=field(p*3.5+flow*2.1);
    float high=field(p*7.9+flow*4.7+vec3(t*.35,0,-t*.23));
    return smoothstep(.24,.82,.57*low+.28*high+.15*curl);
}

const vec2 TAP[8]=vec2[8](vec2(1,0),vec2(.707,.707),vec2(0,1),vec2(-.707,.707),
    vec2(-1,0),vec2(-.707,-.707),vec2(0,-1),vec2(.707,-.707));
void main(){
    vec4 m=texture(Mask,uv);
    vec2 px=1./Size;
    float scale=clamp(Size.y/800.,.85,2.65);
    float edge=0., surround=0., body=0.;
    for(int i=0;i<8;i++){
        vec4 h=texture(Mask,uv+TAP[i]*scale*1.55*px);
        float fold=step(.006,abs(h.g-m.g))+smoothstep(.009,.026,abs(h.b-m.b));
        edge=max(edge,max(abs(h.a-m.a),min(1.,fold)*h.a*m.a*.72));
        body+=h.a;
    }
    vec3 cool=mix(vec3(.77,.927,1.),vec3(1.,.42,.38),Blocked);
    if(m.a<.5){
        // A narrow halo and soft moving vapour on the outside of the actual silhouette.
        vec2 drift=vec2(sin(uv.y*47.+Time*1.7)*1.5,-2.-sin(uv.x*32.+Time*1.5)*1.6);
        for(int i=0;i<8;i++) {
            vec2 d=TAP[i]*scale;
            surround+=texture(Mask,uv+(d*4.3+drift*.48)*px).a;
            surround+=texture(Mask,uv+(d*9.+drift)*px).a*.52;
        }
        float density=surround/12.16;
        if(density<.001 && body<.01)discard;
        float cloud=field(vec3(gl_FragCoord.xy/(scale*19.)-vec2(0,Time*.86),Time*.36));
        float glow=density*(.34+cloud*.56)+body*.043;
        fragColor=vec4(mix(cool,vec3(1.),edge*.72),min(.88,glow+edge*.34));
        return;
    }
    float z=texture(ShapeDepth,uv).r;
    vec4 camera=InverseClip*vec4(uv*2.-1.,z*2.-1.,1.);
    vec3 p=camera.xyz/camera.w+Origin;
    float veil=mist(mix(p,floor(p*32.+.5)/32.,.56));
    // The rim follows the quads and holes of the real mesh. The core stays translucent.
    float light=clamp(.17+.47*veil+.29*m.r+.23*edge,0.,1.);
    vec3 tint=mix(cool*.82,vec3(1.,1.,1.),light);
    tint=mix(tint,vec3(1.,.43,.38),Blocked*.62);
    float alpha=.16+.40*veil+.14*m.r+.56*edge;
    fragColor=vec4(tint,min(.965,alpha));
}
