package org.liziyowo.mineclash.client.card;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 从卡牌边框贴图的 alpha 通道自动找出“肖像窗口”。
 *
 * <p>约定边框 PNG 的外部轮廓与中间肖像区都是透明的。这里把与贴图边缘连通的外部透明区排除，
 * 在剩余的内部透明区域中取面积最大的一个，并返回它的归一化包围盒。卡面只画在这个窗口内，
 * 再叠上边框贴图；因此即使边框是不规则图形，卡面也会被边框遮挡裁切，而不会露出矩形底。</p>
 */
public final class CardFrameGeometry {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int ALPHA_THRESHOLD = 32;
    private static final Map<ResourceLocation, Optional<Portrait>> CACHE = new ConcurrentHashMap<>();

    private CardFrameGeometry() {
    }

    /** 肖像窗口在整张卡牌矩形内的位置，坐标范围 0-1。 */
    record Portrait(float x, float y, float width, float height) {
    }

    public static void clearCache() {
        CACHE.clear();
        CardPaint.clear();
    }

    static Optional<Portrait> portrait(ResourceLocation frameTexture) {
        return CACHE.computeIfAbsent(frameTexture, CardFrameGeometry::load);
    }

    private static Optional<Portrait> load(ResourceLocation frameTexture) {
        Minecraft minecraft = Minecraft.getInstance();
        Resource resource = minecraft.getResourceManager().getResource(frameTexture).orElse(null);
        if (resource == null) return Optional.empty();
        try (InputStream input = resource.open(); NativeImage image = NativeImage.read(input)) {
            int width = image.getWidth();
            int height = image.getHeight();
            if (width <= 0 || height <= 0) return Optional.empty();
            int size = width * height;
            boolean[] transparent = new boolean[size];
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int pixel = image.getPixelRGBA(x, y);
                    transparent[x + y * width] = ((pixel >>> 24) & 0xFF) < ALPHA_THRESHOLD;
                }
            }

            boolean[] visited = new boolean[size];
            ArrayDeque<Integer> queue = new ArrayDeque<>();
            for (int x = 0; x < width; x++) {
                enqueue(x, transparent, visited, queue);
                enqueue(x + (height - 1) * width, transparent, visited, queue);
            }
            for (int y = 0; y < height; y++) {
                enqueue(y * width, transparent, visited, queue);
                enqueue(y * width + width - 1, transparent, visited, queue);
            }
            flood(transparent, visited, queue, width, height);

            int bestArea = 0;
            int bestMinX = 0;
            int bestMinY = 0;
            int bestMaxX = -1;
            int bestMaxY = -1;
            for (int start = 0; start < size; start++) {
                if (!transparent[start] || visited[start]) continue;
                visited[start] = true;
                queue.add(start);
                int area = 0;
                int minX = width;
                int minY = height;
                int maxX = -1;
                int maxY = -1;
                while (!queue.isEmpty()) {
                    int index = queue.poll();
                    int x = index % width;
                    int y = index / width;
                    area++;
                    if (x < minX) minX = x;
                    if (y < minY) minY = y;
                    if (x > maxX) maxX = x;
                    if (y > maxY) maxY = y;
                    if (x > 0) enqueue(index - 1, transparent, visited, queue);
                    if (x + 1 < width) enqueue(index + 1, transparent, visited, queue);
                    if (y > 0) enqueue(index - width, transparent, visited, queue);
                    if (y + 1 < height) enqueue(index + width, transparent, visited, queue);
                }
                if (area > bestArea) {
                    bestArea = area;
                    bestMinX = minX;
                    bestMinY = minY;
                    bestMaxX = maxX;
                    bestMaxY = maxY;
                }
            }
            if (bestArea <= 0) return Optional.empty();

            int minX = Math.max(0, bestMinX - 1);
            int minY = Math.max(0, bestMinY - 1);
            int maxX = Math.min(width - 1, bestMaxX + 1);
            int maxY = Math.min(height - 1, bestMaxY + 1);
            return Optional.of(new Portrait(
                    minX / (float) width,
                    minY / (float) height,
                    (maxX - minX + 1) / (float) width,
                    (maxY - minY + 1) / (float) height));
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("Failed to read card frame geometry from {}", frameTexture, e);
            return Optional.empty();
        }
    }

    private static void flood(boolean[] transparent, boolean[] visited, ArrayDeque<Integer> queue,
                              int width, int height) {
        while (!queue.isEmpty()) {
            int index = queue.poll();
            int x = index % width;
            int y = index / width;
            if (x > 0) enqueue(index - 1, transparent, visited, queue);
            if (x + 1 < width) enqueue(index + 1, transparent, visited, queue);
            if (y > 0) enqueue(index - width, transparent, visited, queue);
            if (y + 1 < height) enqueue(index + width, transparent, visited, queue);
        }
    }

    private static void enqueue(int index, boolean[] transparent, boolean[] visited, ArrayDeque<Integer> queue) {
        if (transparent[index] && !visited[index]) {
            visited[index] = true;
            queue.add(index);
        }
    }
}
