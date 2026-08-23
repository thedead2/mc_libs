package de.thedead2.mc_libs.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import de.thedead2.mc_libs.gui.misc.Area;
import de.thedead2.mc_libs.gui.misc.GradientColor;
import de.thedead2.mc_libs.gui.misc.ObjectFit;
import de.thedead2.mc_libs.gui.textures.TextureInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector2d;
import org.joml.Vector3f;

import java.awt.*;
import java.text.DecimalFormat;
import java.util.Arrays;

public class RenderUtils {
    private static final DecimalFormat DEBUG_FORMAT = new DecimalFormat("0.00 px");

    /**
     * Rotates the given {@link Matrix4f} around the given point
     *
     * @param matrix4f the {@link Matrix4f} to rotate
     * @param rotation the rotation in form of a {@link Quaternionf} to apply to the {@link PoseStack}
     * @param anchor   the rotation point in form of a {@link Vector3f}
     **/
    public static void rotateAround(Matrix4f matrix4f, Quaternionf rotation, Vector3f anchor) {
        rotateAround(matrix4f, rotation, anchor.x, anchor.y, anchor.z);
    }

    /**
     * Rotates the given {@link Matrix4f} around the given point
     *
     * @param matrix4f the {@link Matrix4f} to rotate
     * @param rotation the rotation in form of a {@link Quaternionf} to apply to the {@link PoseStack}
     * @param pX       the x coordinate of the rotation point
     * @param pY       the y coordinate of the rotation point
     * @param pZ       the z coordinate of the rotation point
     **/
    public static void rotateAround(Matrix4f matrix4f, Quaternionf rotation, float pX, float pY, float pZ) {
        matrix4f.rotateAround(rotation, pX, pY, pZ);
    }

    /**
     * Scales the given {@link Matrix4f} around the given point
     *
     * @param matrix4f the {@link Matrix4f} to scale
     * @param scale    the scaling factor in form of a {@link Vector3f}
     * @param anchor   the scaling point in form of a {@link Vector3f}
     **/
    public static void scaleAround(Matrix4f matrix4f, Vector3f scale, Vector3f anchor) {
        scaleAround(matrix4f, scale.x, scale.y, scale.z, anchor.x, anchor.y, anchor.z);
    }

    /**
     * Scales the given {@link Matrix4f} around the given point
     *
     * @param matrix4f the {@link Matrix4f} to scale
     * @param scaleX   the scale factor of the x-axis
     * @param scaleY   the scale factor of the y-axis
     * @param scaleZ   the scale factor of the z-axis
     * @param pX       the x coordinate of the scaling point
     * @param pY       the y coordinate of the scaling point
     * @param pZ       the z coordinate of the scaling point
     **/
    public static void scaleAround(Matrix4f matrix4f, float scaleX, float scaleY, float scaleZ, float pX, float pY, float pZ) {
        matrix4f.scaleAround(scaleX, scaleY, scaleZ, pX, pY, pZ);
    }

    public static Vector3f getScreenCenter() {
        return new Vector3f(getScreenWidth() / 2, getScreenHeight() / 2, 0);
    }

    public static float getScreenWidth() {
        return Minecraft.getInstance().getWindow().getGuiScaledWidth();
    }

    public static float getScreenHeight() {
        return Minecraft.getInstance().getWindow().getGuiScaledHeight();
    }

    public static int convertColor(int[] colorHolder) {
        return ((colorHolder[3] & 255) << 24) |
                ((colorHolder[0] & 255) << 16) |
                ((colorHolder[1] & 255) << 8) |
                ((colorHolder[2] & 255));
    }

    public static void renderImage(GuiGraphics guiGraphics, TextureInfo textureInfo, Area area) {
        //renderAreaDebug(guiGraphics, area, Color.RED.getRGB(), Color.GREEN.getRGB());
        //renderMousePosDebug(guiGraphics);

        RenderSystem.enableBlend();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, textureInfo.getTextureLocation());

        ObjectFit.RenderBounds bounds = textureInfo.getObjectFit().getBounds(textureInfo, area);
        float zPos = area.getZ();
        float[] colorShift = textureInfo.getColorShift();

        Matrix4f matrix = guiGraphics.pose().last().pose();
        BufferBuilder bufferbuilder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        bufferbuilder.addVertex(matrix, bounds.xMin(), bounds.yMax(), zPos).setColor(colorShift[0], colorShift[1], colorShift[2], colorShift[3]).setUv(bounds.uMin(), bounds.vMax());
        bufferbuilder.addVertex(matrix, bounds.xMax(), bounds.yMax(), zPos).setColor(colorShift[0], colorShift[1], colorShift[2], colorShift[3]).setUv(bounds.uMax(), bounds.vMax());
        bufferbuilder.addVertex(matrix, bounds.xMax(), bounds.yMin(), zPos).setColor(colorShift[0], colorShift[1], colorShift[2], colorShift[3]).setUv(bounds.uMax(), bounds.vMin());
        bufferbuilder.addVertex(matrix, bounds.xMin(), bounds.yMin(), zPos).setColor(colorShift[0], colorShift[1], colorShift[2], colorShift[3]).setUv(bounds.uMin(), bounds.vMin());

        BufferUploader.drawWithShader(bufferbuilder.buildOrThrow());

        RenderSystem.disableBlend();
    }

    public static void renderMousePosDebug(GuiGraphics guiGraphics) {
        Vector2d mousePos = getMousePos();

        renderCrossDebug(guiGraphics, (float) (mousePos.x), (float) (mousePos.y), 9999, 6, Color.BLUE.getRGB());
    }

    public static void renderAreaDebug(GuiGraphics guiGraphics, Area area, int outerColor, int innerColor) {
        renderSquareOutlineDebug(guiGraphics, area.getX(), area.getXMax(), area.getY(), area.getYMax(), area.getZ(), outerColor);
        renderSquareOutlineDebug(guiGraphics, area.getInnerX(), area.getInnerXMax(), area.getInnerY(), area.getInnerYMax(), area.getZ(), innerColor);
    }

    public static void renderSquareOutlineDebug(GuiGraphics guiGraphics, float xMin, float xMax, float yMin, float yMax, float zPos, int color) {
        renderSquareOutline(guiGraphics, xMin, xMax, yMin, yMax, zPos, color);

        float height = yMax - yMin;
        float width = xMax - xMin;
        Font font = Minecraft.getInstance().font;
        double scale = Minecraft.getInstance().getWindow().getGuiScale();
        guiGraphics.drawCenteredString(font, DEBUG_FORMAT.format(width * scale), (int) (xMin + (width / 2)), (int) (yMin - font.lineHeight - 1), color);
        guiGraphics.drawCenteredString(font, DEBUG_FORMAT.format(height * scale), (int) (xMax + (float) font.width(DEBUG_FORMAT.format(height * scale)) / 2), (int) (yMin + ((height - (float) (font.lineHeight)) / 2)), color);
    }

    public static void renderCross(GuiGraphics guiGraphics, float xPos, float yPos, float zPos, float width, int color) {
        horizontalLine(guiGraphics, xPos - width / 2, xPos + width / 2, yPos, zPos, 1, color);
        verticalLine(guiGraphics, xPos, yPos - width / 2, yPos + width / 2, zPos, 1, color);
    }

    public static void renderCrossDebug(GuiGraphics guiGraphics, float xPos, float yPos, float zPos, float width, int color) {
        renderCross(guiGraphics, xPos, yPos, zPos, width, color);

        Font font = Minecraft.getInstance().font;
        double scale = Minecraft.getInstance().getWindow().getGuiScale();

        String text = "x: " + DEBUG_FORMAT.format(xPos * scale) + ", y: " + DEBUG_FORMAT.format(yPos * scale);
        guiGraphics.drawCenteredString(font, text, (int) xPos, (int) (yPos + 2), color);
    }

    public static void linearGradient(GuiGraphics guiGraphics, float xMin, float xMax, float yMin, float yMax, float zPos, float degrees, GradientColor... colors) {
        guiGraphics.pose().pushPose();
        //guiGraphics.enableScissor(Math.round(xMin), Math.round(yMin), Math.round(xMax), Math.round(yMax));
        Arrays.sort(colors);

        float height = yMax - yMin;
        float width = xMax - xMin;
        float scale = scaleToFit(width, height, degrees);

        Vector3f center = getCenter(xMin, yMin, zPos, width, height);
        rotateAround(guiGraphics.pose(), Axis.ZP.rotationDegrees(degrees), center);
        scaleAround(guiGraphics.pose(), new Vector3f(scale, scale, 1), center);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        BufferBuilder bufferbuilder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

        fillLinearGradient(guiGraphics.pose().last().pose(), bufferbuilder, xMin, xMin + width, yMin, yMin + height, zPos, height, colors);

        BufferUploader.drawWithShader(bufferbuilder.buildOrThrow());

        RenderSystem.disableBlend();
        //RenderSystem.disableScissor();
        guiGraphics.pose().popPose();
    }

    /**
     * @return a scale factor to scale an object with a given rotation to fit to the bounding box defined by the given width and height, so that there is no empty space within the bounding box
     */
    public static float scaleToFit(float width, float height, float degrees) {
        double radians = Math.toRadians(degrees);
        double sin = Math.abs(Math.sin(radians));
        double cos = Math.abs(Math.cos(radians));

        float W = (float) (width * cos + height * sin);
        float H = (float) (width * sin + height * cos);

        return Math.max(W / width, H / height);
    }

    public static Vector3f getCenter(float xPos, float yPos, float zPos, float objectWidth, float objectHeight) {
        float a = objectWidth / 2;
        float b = objectHeight / 2;

        return new Vector3f(xPos + a, yPos + b, zPos);
    }

    /**
     * Rotates the given {@link PoseStack} around the given point
     *
     * @param poseStack the {@link PoseStack} to rotate
     * @param rotation  the rotation in form of a {@link Quaternionf} to apply to the {@link PoseStack}
     * @param anchor    the rotation point in form of a {@link Vector3f}
     **/
    public static void rotateAround(PoseStack poseStack, Quaternionf rotation, Vector3f anchor) {
        rotateAround(poseStack, rotation, anchor.x, anchor.y, anchor.z);
    }

    /**
     * Scales the given {@link PoseStack} around the given point
     *
     * @param poseStack the {@link PoseStack} to scale
     * @param scale     the scaling factor in form of a {@link Vector3f}
     * @param anchor    the scaling point in form of a {@link Vector3f}
     **/
    public static void scaleAround(PoseStack poseStack, Vector3f scale, Vector3f anchor) {
        scaleAround(poseStack, scale.x, scale.y, scale.z, anchor.x, anchor.y, anchor.z);
    }

    private static void fillLinearGradient(Matrix4f matrix, VertexConsumer builder, float xMin, float xMax, float yMin, float yMax, float zPos, float height, GradientColor... colors) {
        GradientColor first = colors[0];

        _fillColor(matrix, builder, xMin, xMax, yMin, yMin + first.stopPercent() * height, zPos, first.red(), first.green(), first.blue(), first.alpha());

        for (int i = 0; i < colors.length; i++) {
            GradientColor colorA = colors[i];
            GradientColor colorB = (i + 1) < colors.length ? colors[i + 1] : null;
            float aYPos = yMin + colorA.stopPercent() * height;
            float bYPos = colorB == null ? yMax : yMin + colorB.stopPercent() * height;

            if (colorB != null) {
                _fillGradient(matrix, builder, xMin, xMax, aYPos, bYPos, zPos, colorA.red(), colorA.green(), colorA.blue(), colorA.alpha(), colorB.red(), colorB.green(), colorB.blue(), colorB.alpha());
            }
        }

        GradientColor last = colors[colors.length - 1];

        _fillColor(matrix, builder, xMin, xMax, yMin + last.stopPercent() * height, yMax, zPos, last.red(), last.green(), last.blue(), last.alpha());
    }

    /**
     * Rotates the given {@link PoseStack} around the given point
     *
     * @param poseStack the {@link PoseStack} to rotate
     * @param rotation  the rotation in form of a {@link Quaternionf} to apply to the {@link PoseStack}
     * @param pX        the x coordinate of the rotation point
     * @param pY        the y coordinate of the rotation point
     * @param pZ        the z coordinate of the rotation point
     **/
    public static void rotateAround(PoseStack poseStack, Quaternionf rotation, float pX, float pY, float pZ) {
        Matrix4f matrix4f = new Matrix4f();

        matrix4f.rotateAround(rotation, pX, pY, pZ);
        poseStack.mulPose(matrix4f);
    }

    /**
     * Scales the given {@link PoseStack} around the given point
     *
     * @param poseStack the {@link PoseStack} to scale
     * @param scaleX    the scale factor of the x-axis
     * @param scaleY    the scale factor of the y-axis
     * @param scaleZ    the scale factor of the z-axis
     * @param pX        the x coordinate of the scaling point
     * @param pY        the y coordinate of the scaling point
     * @param pZ        the z coordinate of the scaling point
     **/
    public static void scaleAround(PoseStack poseStack, float scaleX, float scaleY, float scaleZ, float pX, float pY, float pZ) {
        Matrix4f matrix4f = new Matrix4f();

        matrix4f.scaleAround(scaleX, scaleY, scaleZ, pX, pY, pZ);
        poseStack.mulPose(matrix4f);
    }

    private static void _fillColor(Matrix4f matrix, VertexConsumer builder, float xMin, float xMax, float yMin, float yMax, float zPos, int red, int green, int blue, int alpha) {
        _fillGradient(matrix, builder, xMin, xMax, yMin, yMax, zPos, red, green, blue, alpha, red, green, blue, alpha);
    }

    private static void _fillGradient(Matrix4f matrix, VertexConsumer builder, float xMin, float xMax, float yMin, float yMax, float zPos, int redA, int greenA, int blueA, int alphaA, int redB, int greenB, int blueB, int alphaB) {
        builder.addVertex(matrix, xMax, yMin, zPos).setColor(redA, greenA, blueA, alphaA);
        builder.addVertex(matrix, xMin, yMin, zPos).setColor(redA, greenA, blueA, alphaA);
        builder.addVertex(matrix, xMin, yMax, zPos).setColor(redB, greenB, blueB, alphaB);
        builder.addVertex(matrix, xMax, yMax, zPos).setColor(redB, greenB, blueB, alphaB);
    }

    public static void radialGradient(GuiGraphics guiGraphics, float xMin, float xMax, float yMin, float yMax, float zPos, GradientColor... colors) {
        guiGraphics.pose().pushPose();

        Arrays.sort(colors);
        //guiGraphics.enableScissor(Math.round(xMin), Math.round(yMin), Math.round(xMax), Math.round(yMax));

        float height = yMax - yMin;
        float width = xMax - xMin;
        float diagonal = (float) Math.sqrt((height * height) + (width * width));

        Vector3f center = getCenter(xMin, yMin, zPos, width, height);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder bufferbuilder = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);

        fillRadialGradient(guiGraphics.pose().last().pose(), bufferbuilder, center.x, center.y, zPos, diagonal / 2, colors);

        BufferUploader.drawWithShader(bufferbuilder.buildOrThrow());

        RenderSystem.disableBlend();
        //RenderSystem.disableScissor();

        guiGraphics.pose().popPose();
    }

    private static void fillRadialGradient(Matrix4f matrix, BufferBuilder bufferBuilder, float xPos, float yPos, float zPos, float radius, GradientColor... colors) {
        GradientColor first = colors[0];

        _fillCircleOutline(matrix, bufferBuilder, xPos, yPos, zPos, 0, 0, radius * first.stopPercent(), radius * first.stopPercent(), 0, 1f, first.red(), first.green(), first.blue(), first.alpha());

        for (int i = 0; i < colors.length; i++) {
            GradientColor colorA = colors[i];
            GradientColor colorB = (i + 1) < colors.length ? colors[i + 1] : null;

            float innerRadius = colorA.stopPercent() * radius;
            float outerRadius = colorB != null ? colorB.stopPercent() * radius : radius;

            if (colorB != null) {
                _fillCircleOutlineGradient(matrix, bufferBuilder, xPos, yPos, zPos, innerRadius, innerRadius, outerRadius, outerRadius, 0, 1f, colorA.red(), colorA.green(), colorA.blue(), colorA.alpha(), colorB.red(), colorB.green(), colorB.blue(), colorB.alpha());
            }
        }

        GradientColor last = colors[colors.length - 1];

        _fillCircleOutline(matrix, bufferBuilder, xPos, yPos, zPos, last.stopPercent() * radius, last.stopPercent() * radius, radius, radius, 0, 1f, last.red(), last.green(), last.blue(), last.alpha());
    }

    private static void _fillCircleOutline(Matrix4f matrix, VertexConsumer bufferBuilder, float xPos, float yPos, float zPos, float innerXRadius, float innerYRadius, float outerXRadius, float outerYRadius, float startPercent, float percentFilled, int red, int green, int blue, int alpha) {
        _fillCircleOutlineGradient(matrix, bufferBuilder, xPos, yPos, zPos, innerXRadius, innerYRadius, outerXRadius, outerYRadius, startPercent, percentFilled, red, green, blue, alpha, red, green, blue, alpha);
    }

    private static void _fillCircleOutlineGradient(Matrix4f matrix, VertexConsumer bufferBuilder, float xPos, float yPos, float zPos, float innerXRadius, float innerYRadius, float outerXRadius, float outerYRadius, float startPercent, float percentFilled, int redA, int greenA, int blueA, int alphaA, int redB, int greenB, int blueB, int alphaB) {
        final int vertices = Mth.floor(percentFilled * 100);

        for (int i = vertices; i >= 0; --i) {
            float f = (float) (((startPercent * 100) + (percentFilled * 100) * (double) i / vertices) * (2 * Math.PI) / 100);
            float sin = (float) Math.sin(f);
            float cos = (float) Math.cos(f);
            float outerXOffset = sin * outerXRadius;
            float outerYOffset = cos * outerYRadius;
            float innerXOffset = sin * innerXRadius;
            float innerYOffset = cos * innerYRadius;

            bufferBuilder.addVertex(matrix, xPos + innerXOffset, yPos - innerYOffset, zPos).setColor(redA, greenA, blueA, alphaA);
            bufferBuilder.addVertex(matrix, xPos + outerXOffset, yPos - outerYOffset, zPos).setColor(redB, greenB, blueB, alphaB);
        }
    }

    public static void radialGradient(GuiGraphics guiGraphics, float xPos, float yPos, float zPos, float radius, GradientColor... colors) {
        guiGraphics.pose().pushPose();

        Arrays.sort(colors);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder bufferbuilder = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);

        fillRadialGradient(guiGraphics.pose().last().pose(), bufferbuilder, xPos, yPos, zPos, radius, colors);

        BufferUploader.drawWithShader(bufferbuilder.buildOrThrow());

        RenderSystem.disableBlend();

        guiGraphics.pose().popPose();
    }

    public static Vector2d getMousePos() {
        Minecraft minecraft = Minecraft.getInstance();
        double mouseX = (minecraft.mouseHandler.xpos() * minecraft.getWindow().getGuiScaledWidth() / minecraft.getWindow().getScreenWidth());
        double mouseY = (minecraft.mouseHandler.ypos() * minecraft.getWindow().getGuiScaledHeight() / minecraft.getWindow().getScreenHeight());

        return new Vector2d(mouseX, mouseY);
    }

    public static int changeAlpha(int color, float alphaPercent) {
        return Math.max(Math.round(alphaPercent * 255), 4) << 24 | color & 0xFFFFFF; //TODO: Find out why the alpha of the color stays by one when under 4???
    }

    public static void horizontalLine(GuiGraphics guiGraphics, float xMin, float xMax, float yPos, float zPos, float lineWidth, int color) {
        if (xMax < xMin) {
            float i = xMin;
            xMin = xMax;
            xMax = i;
        }

        fill(guiGraphics, xMin, xMax, yPos - lineWidth / 2, yPos + lineWidth / 2, zPos, color);
    }

    public static void verticalLine(GuiGraphics guiGraphics, float xPos, float yMin, float yMax, float zPos, float lineWidth, int color) {
        if (yMax < yMin) {
            float i = yMin;
            yMin = yMax;
            yMax = i;
        }

        fill(guiGraphics, xPos - lineWidth / 2, xPos + lineWidth / 2, yMin, yMax, zPos, color);
    }

    public static void fill(GuiGraphics guiGraphics, float xMin, float xMax, float yMin, float yMax, float z, int color) {
        if (xMin < xMax) {
            float i = xMin;
            xMin = xMax;
            xMax = i;
        }

        if (yMin < yMax) {
            float j = yMin;
            yMin = yMax;
            yMax = j;
        }

        int alpha = (color >> 24 & 255);
        int red = (color >> 16 & 255);
        int green = (color >> 8 & 255);
        int blue = (color & 255);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        BufferBuilder bufferbuilder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        _fillColor(guiGraphics.pose().last().pose(), bufferbuilder, xMin, xMax, yMin, yMax, z, red, green, blue, alpha);
        BufferUploader.drawWithShader(bufferbuilder.buildOrThrow());

        RenderSystem.disableBlend();
    }

    public static void renderArea(GuiGraphics guiGraphics, Area area, int outerColor, int innerColor) {
        renderSquareOutline(guiGraphics, area.getX(), area.getXMax(), area.getY(), area.getYMax(), area.getZ(), outerColor);
        renderSquareOutline(guiGraphics, area.getInnerX(), area.getInnerXMax(), area.getInnerY(), area.getInnerYMax(), area.getZ(), innerColor);
    }

    public static void renderSquareOutline(GuiGraphics guiGraphics, float xMin, float xMax, float yMin, float yMax, float zPos, int color) {
        horizontalLine(guiGraphics, xMin, xMax, yMin, zPos, 1, color);
        horizontalLine(guiGraphics, xMin, xMax, yMax, zPos, 1, color);
        verticalLine(guiGraphics, xMin, yMin, yMax, zPos, 1, color);
        verticalLine(guiGraphics, xMax, yMin, yMax, zPos, 1, color);
    }
}
