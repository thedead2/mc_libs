package de.thedead2.mc_libs.gui.misc;

import de.thedead2.mc_libs.gui.textures.TextureInfo;

public enum ObjectFit {

    FILL {
        @Override
        public RenderBounds getBounds(TextureInfo t, Area a) {
            return new RenderBounds(
                    a.getInnerX(), a.getInnerY(), a.getInnerXMax(), a.getInnerYMax(),
                    t.getUMin(), t.getVMin(), t.getUMax(), t.getVMax()
            );
        }
    },

    CONTAIN {
        @Override
        public RenderBounds getBounds(TextureInfo t, Area a) {
            float targetAspect = a.getInnerWidth() / a.getInnerHeight();
            float imgAspect = t.getAspectRatio();

            float renderW = a.getInnerWidth();
            float renderH = a.getInnerHeight();

            if (targetAspect > imgAspect) {
                renderW = renderH * imgAspect;
            } else {
                renderH = renderW / imgAspect;
            }

            float xOffset = (a.getInnerWidth() - renderW) / 2.0f;
            float yOffset = (a.getInnerHeight() - renderH) / 2.0f;

            float xMin = a.getInnerX() + xOffset;
            float yMin = a.getInnerY() + yOffset;

            return new RenderBounds(
                    xMin, yMin, xMin + renderW, yMin + renderH,
                    t.getUMin(), t.getVMin(), t.getUMax(), t.getVMax()
            );
        }
    },

    COVER {
        @Override
        public RenderBounds getBounds(TextureInfo t, Area a) {
            float targetAspect = a.getInnerWidth() / a.getInnerHeight();
            float imgAspect = t.getAspectRatio();

            float uMin = t.getUMin();
            float uMax = t.getUMax();
            float vMin = t.getVMin();
            float vMax = t.getVMax();

            if (targetAspect > imgAspect) {
                float visibleHeightRatio = targetAspect / imgAspect;
                float center = (vMin + vMax) / 2.0f;
                float halfSpan = ((vMax - vMin) / visibleHeightRatio) / 2.0f;
                vMin = center - halfSpan;
                vMax = center + halfSpan;
            } else {
                float visibleWidthRatio = imgAspect / targetAspect;
                float center = (uMin + uMax) / 2.0f;
                float halfSpan = ((uMax - uMin) / visibleWidthRatio) / 2.0f;
                uMin = center - halfSpan;
                uMax = center + halfSpan;
            }

            return new RenderBounds(
                    a.getInnerX(), a.getInnerY(), a.getInnerXMax(), a.getInnerYMax(),
                    uMin, vMin, uMax, vMax
            );
        }
    },

    NONE {
        @Override
        public RenderBounds getBounds(TextureInfo t, Area a) {
            float renderW = t.getTextureWidth();
            float renderH = t.getTextureHeight();

            float xOffset = (a.getInnerWidth() - renderW) / 2.0f;
            float yOffset = (a.getInnerHeight() - renderH) / 2.0f;

            float xMin = a.getInnerX() + xOffset;
            float yMin = a.getInnerY() + yOffset;

            return new RenderBounds(
                    xMin, yMin, xMin + renderW, yMin + renderH,
                    t.getUMin(), t.getVMin(), t.getUMax(), t.getVMax()
            );
        }
    },

    SCALE_DOWN {
        @Override
        public RenderBounds getBounds(TextureInfo t, Area a) {
            if (t.getTextureWidth() > a.getInnerWidth() || t.getTextureHeight() > a.getInnerHeight()) {
                return CONTAIN.getBounds(t, a);
            }
            return NONE.getBounds(t, a);
        }
    };

    public abstract RenderBounds getBounds(TextureInfo textureInfo, Area area);

    public record RenderBounds(
            float xMin, float yMin, float xMax, float yMax,
            float uMin, float vMin, float uMax, float vMax
    ) {}
}
