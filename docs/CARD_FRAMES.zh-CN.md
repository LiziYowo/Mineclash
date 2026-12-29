# 卡牌边框资源说明

`assets/mineclash/textures/card/frame/` 下的边框来自《皇室战争》官方 APK 提取素材，
由开源仓库 [smlbiobot/cr-cardgen](https://github.com/smlbiobot/cr-cardgen) 的
`cardgen/src` 中的背景、边框和蒙版素材合成。

## 对应关系

| 稀有度 | 背景 | 外框 | 艺术区蒙版 |
| --- | --- | --- | --- |
| common | `bg-commons.png` | `frame-card.png` | `mask-card.png` |
| rare | `bg-rare.png` | `frame-card.png` | `mask-card.png` |
| epic | `bg-epic.png` | `frame-card.png` | `mask-card.png` |
| legendary | `bg-legendary.png` | `frame-legendary.png` | `mask-legendary.png` |
| hero | `bg-champion.png` | `frame-champion.png` | `mask-champion.png` |
| undefined | 取 common 去色 | `frame-card.png` | `mask-card.png` |

## 处理方式

1. 将背景和外框按 alpha 合成，得到完整卡面底图。
2. 使用艺术区蒙版挖出透明肖像窗口：蒙版内、外框透明的像素设为完全透明；
   外框有像素的地方保留外框，从而保证金属装饰仍盖在卡面之上。
3. 保留原始 `302×363` 分辨率和 RGBA 透明通道。

处理后的边框贴图可以直接作为 `CardRarityDefinition.frame` 使用。项目里的
`CardFrameGeometry` 会从透明轮廓中自动找出最大的内部透明窗口作为卡面区域。

## 素材归属

原始卡牌边框与背景素材归 Supercell 所有，这里仅作为非官方粉丝模组的界面素材使用。
如果后续需要公开分发或商用，应先确认素材授权，或替换为原创边框。
