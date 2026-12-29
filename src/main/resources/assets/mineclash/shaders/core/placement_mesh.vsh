#version 150
uniform mat4 Clip;
in vec3 Position;
in vec2 UV0;
in vec4 Color;
out vec2 tex;
out vec4 info;
void main(){
    gl_Position=Clip*vec4(Position,1.);
    vec3 n=normalize(Color.rgb*2.-1.);
    float light=.45+.32*dot(n,normalize(vec3(-.4,1.,.24)))+.20*(1.-abs(dot(n,normalize(Position))));
    info=vec4(clamp(light,0.,1.),Color.a,clamp(length(Position)/48.,0.,1.),1.);
    tex=UV0;
}
