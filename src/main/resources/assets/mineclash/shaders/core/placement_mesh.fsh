#version 150
uniform sampler2D Surface;
in vec2 tex;
in vec4 info;
out vec4 fragColor;
void main(){
    if(texture(Surface,tex).a<.16) discard;
    fragColor=info;
}
