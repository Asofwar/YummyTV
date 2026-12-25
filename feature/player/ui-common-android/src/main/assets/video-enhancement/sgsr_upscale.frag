// Snapdragon Game Super Resolution 1 (sgsr1_shader_mobile.frag), https://github.com/SnapdragonStudios/snapdragon-gsr
// Changes: RGBA mode only; the 12 green samples are read by texel index, with a texelFetch fallback for OpenGL ES 3.0.
// The #version line and USE_TEXTURE_GATHER are added by SgsrUpscaleGlEffect.
//
// Copyright (c) 2023, Qualcomm Innovation Center, Inc. All rights reserved.
//
// Redistribution and use in source and binary forms, with or without
// modification, are permitted provided that the following conditions are met:
//
// 1. Redistributions of source code must retain the above copyright notice,
//    this list of conditions and the following disclaimer.
//
// 2. Redistributions in binary form must reproduce the above copyright notice,
//    this list of conditions and the following disclaimer in the documentation
//    and/or other materials provided with the distribution.
//
// 3. Neither the name of the copyright holder nor the names of its contributors
//    may be used to endorse or promote products derived from this software
//    without specific prior written permission.
//
// THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
// AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
// IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
// ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE
// LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
// CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
// SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
// INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
// CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
// ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
// POSSIBILITY OF SUCH DAMAGE.
//
// SPDX-License-Identifier: BSD-3-Clause

precision mediump float;
precision highp int;

uniform mediump sampler2D uTexSampler;
uniform highp vec2 uInputSize;
in highp vec2 vTexCoord;
out vec4 outColor;

const float EDGE_THRESHOLD = 8.0 / 255.0;
const float EDGE_SHARPNESS = 2.0;
const float MAX_DELTA = 23.0 / 255.0;

// Green of the 2x2 block whose lowest texel is p, in textureGather order: (0,1), (1,1), (1,0), (0,0).
vec4 gatherGreen(ivec2 p) {
#ifdef USE_TEXTURE_GATHER
  return textureGather(uTexSampler, (vec2(p) + 1.0) / uInputSize, 1);
#else
  ivec2 last = ivec2(uInputSize) - 1;
  ivec2 a = clamp(p, ivec2(0), last);
  ivec2 b = clamp(p + 1, ivec2(0), last);
  return vec4(
      texelFetch(uTexSampler, ivec2(a.x, b.y), 0).g,
      texelFetch(uTexSampler, b, 0).g,
      texelFetch(uTexSampler, ivec2(b.x, a.y), 0).g,
      texelFetch(uTexSampler, a, 0).g);
#endif
}

float fastLanczos2(float x) {
  float wA = x - 4.0;
  float wB = x * wA - wA;
  return wB * wA * wA;
}

vec2 weightY(float dx, float dy, float c, float std) {
  float x = (dx * dx + dy * dy) * 0.55 + clamp(abs(c) * std, 0.0, 1.0);
  float w = fastLanczos2(x);
  return vec2(w, w * c);
}

void main() {
  vec3 color = textureLod(uTexSampler, vTexCoord, 0.0).rgb;
  highp vec2 position = vTexCoord * uInputSize - 0.5;
  highp vec2 base = floor(position);
  vec2 pl = position - base;
  ivec2 p = ivec2(base);

  vec4 left = gatherGreen(p + ivec2(-1, 0));
  float edgeVote = abs(left.z - left.y) + abs(color.g - left.y) + abs(color.g - left.z);
  if (edgeVote > EDGE_THRESHOLD) {
    vec4 right = gatherGreen(p + ivec2(1, 0));
    vec4 upDown = vec4(gatherGreen(p + ivec2(0, -1)).wz, gatherGreen(p + ivec2(0, 1)).yx);

    float mean = (left.y + left.z + right.x + right.w) * 0.25;
    left -= mean;
    right -= mean;
    upDown -= mean;

    float sum = dot(abs(left) + abs(right) + abs(upDown), vec4(1.0));
    float std = 2.181818 / sum;

    vec2 aWY = weightY(pl.x, pl.y + 1.0, upDown.x, std);
    aWY += weightY(pl.x - 1.0, pl.y + 1.0, upDown.y, std);
    aWY += weightY(pl.x - 1.0, pl.y - 2.0, upDown.z, std);
    aWY += weightY(pl.x, pl.y - 2.0, upDown.w, std);
    aWY += weightY(pl.x + 1.0, pl.y - 1.0, left.x, std);
    aWY += weightY(pl.x, pl.y - 1.0, left.y, std);
    aWY += weightY(pl.x, pl.y, left.z, std);
    aWY += weightY(pl.x + 1.0, pl.y, left.w, std);
    aWY += weightY(pl.x - 1.0, pl.y - 1.0, right.x, std);
    aWY += weightY(pl.x - 2.0, pl.y - 1.0, right.y, std);
    aWY += weightY(pl.x - 2.0, pl.y, right.z, std);
    aWY += weightY(pl.x - 1.0, pl.y, right.w, std);

    float maxY = max(max(left.y, left.z), max(right.x, right.w));
    float minY = min(min(left.y, left.z), min(right.x, right.w));
    float finalY = clamp(EDGE_SHARPNESS * aWY.y / aWY.x, minY, maxY);
    float deltaY = clamp(finalY - (color.g - mean), -MAX_DELTA, MAX_DELTA);
    color = clamp(color + deltaY, 0.0, 1.0);
  }
  outColor = vec4(color, 1.0);
}
