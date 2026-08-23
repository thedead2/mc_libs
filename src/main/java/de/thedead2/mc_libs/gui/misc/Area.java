package de.thedead2.mc_libs.gui.misc;

import de.thedead2.mc_libs.misc.FloatSupplier;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;


import static de.thedead2.mc_libs.gui.misc.ImmutableArea.SCREEN;


public class Area {

    public static final Area EMPTY = new Area(0, 0, 0, 0, 0);

    protected Area parent;
    protected Alignment alignment;
    protected Padding padding;

    protected FloatSupplier xPos;
    protected FloatSupplier yPos;
    protected FloatSupplier zPos;
    protected FloatSupplier width;
    protected FloatSupplier height;

    // Hauptkonstruktor für absolute Werte
    public Area(@NotNull Area parent, @Nullable Alignment alignment, float xPos, float yPos, float zPos, float width, float height, Padding padding) {
        this(parent, alignment, xPos, yPos, zPos, width, height, padding, false);
    }

    // Interner Konstruktor, der steuert, ob B/H relativ oder absolut aufgelöst werden
    private Area(@NotNull Area parent, @Nullable Alignment alignment, float xPos, float yPos, float zPos, float width, float height, Padding padding, boolean isRelative) {
        this.parent = parent;
        this.alignment = alignment != null ? alignment : Alignment.TOP_LEFT;
        this.padding = padding != null ? padding : Padding.NONE;

        if (isRelative) {
            this.width = () -> Mth.clamp(width, 0, 1) * this.parent.getInnerWidth();
            this.height = () -> Mth.clamp(height, 0, 1) * this.parent.getInnerHeight();
        } else {
            this.width = () -> width;
            this.height = () -> height;
        }

        this.xPos = () -> this.alignment.getXPos(this.parent, this.width.getAsFloat(), xPos);
        this.yPos = () -> this.alignment.getYPos(this.parent, this.height.getAsFloat(), yPos);
        this.zPos = () -> zPos;
    }

    // ==========================================
    // FACTORY METHODEN (Absolute & Corners)
    // ==========================================

    public static Area withCorners(float xMin, float xMax, float yMin, float yMax, float zPos, Padding padding) {
        return new Area(xMin, yMin, zPos, xMax - xMin, yMax - yMin, padding);
    }

    public static Area withCorners(float xMin, float xMax, float yMin, float yMax, float zPos) {
        return new Area(xMin, yMin, zPos, xMax - xMin, yMax - yMin);
    }

    public static Area withCorners(@NotNull Area parent, float xMin, float xMax, float yMin, float yMax, float zPos, Padding padding) {
        return new Area(parent, null, xMin, yMin, zPos, xMax - xMin, yMax - yMin, padding);
    }

    // ==========================================
    // FACTORY METHODEN (Relative / Prozentual)
    // ==========================================

    public static Area relative(float xPos, float yPos, float zPos, float relWidth, float relHeight) {
        return relative(SCREEN, null, xPos, yPos, zPos, relWidth, relHeight, Padding.NONE);
    }

    public static Area relative(float xPos, float yPos, float zPos, float relWidth, float relHeight, Padding padding) {
        return relative(SCREEN, null, xPos, yPos, zPos, relWidth, relHeight, padding);
    }

    public static Area relative(@Nullable Alignment alignment, float xPos, float yPos, float zPos, float relWidth, float relHeight) {
        return relative(SCREEN, alignment, xPos, yPos, zPos, relWidth, relHeight, Padding.NONE);
    }

    public static Area relativeTo(@NotNull Area parent, float xPos, float yPos, float zPos, float relWidth, float relHeight) {
        return relative(parent, null, xPos, yPos, zPos, relWidth, relHeight, Padding.NONE);
    }

    public static Area relative(@NotNull Area parent, @Nullable Alignment alignment, float xPos, float yPos, float zPos, float relWidth, float relHeight, Padding padding) {
        return new Area(parent, alignment, xPos, yPos, zPos, relWidth, relHeight, padding, true);
    }

    public static Area relativeWithCorners(float relXMin, float relXMax, float relYMin, float relYMax, float zPos) {
        return relativeWithCorners(SCREEN, relXMin, relXMax, relYMin, relYMax, zPos, Padding.NONE);
    }

    public static Area relativeWithCorners(@NotNull Area parent, float relXMin, float relXMax, float relYMin, float relYMax, float zPos, Padding padding) {
        return new Area(parent, null, relXMin * parent.getInnerWidth(), relYMin * parent.getInnerHeight(), zPos, (relXMax - relXMin), (relYMax - relYMin), padding, true);
    }

    // ==========================================
    // ABSOLUTE KONSTRUKTOREN (Float & Int)
    // ==========================================

    public Area(float xPos, float yPos, float zPos, float width, float height) {
        this(SCREEN, null, xPos, yPos, zPos, width, height, Padding.NONE);
    }

    public Area(@Nullable Alignment alignment, float xPos, float yPos, float zPos, float width, float height) {
        this(SCREEN, alignment, xPos, yPos, zPos, width, height, Padding.NONE);
    }

    public Area(float xPos, float yPos, float zPos, float width, float height, Padding padding) {
        this(SCREEN, null, xPos, yPos, zPos, width, height, padding);
    }

    public Area(@Nullable Alignment alignment, float xPos, float yPos, float zPos, float width, float height, Padding padding) {
        this(SCREEN, alignment, xPos, yPos, zPos, width, height, padding);
    }

    public Area(@NotNull Area parent, float xPos, float yPos, float zPos, float width, float height) {
        this(parent, null, xPos, yPos, zPos, width, height, Padding.NONE);
    }

    public Area(@NotNull Area parent, @Nullable Alignment alignment, float xPos, float yPos, float zPos, float width, float height) {
        this(parent, alignment, xPos, yPos, zPos, width, height, Padding.NONE);
    }

    public Area(int xPos, int yPos, int zPos, int width, int height) {
        this(SCREEN, null, (float) xPos, (float) yPos, (float) zPos, (float) width, (float) height, Padding.NONE);
    }

    public Area(@NotNull Area parent, @Nullable Alignment alignment, int xPos, int yPos, int zPos, int width, int height, Padding padding) {
        this(parent, alignment, (float) xPos, (float) yPos, (float) zPos, (float) width, (float) height, padding);
    }

    public Area(@Nullable Alignment alignment, int xPos, int yPos, int zPos, int width, int height) {
        this(SCREEN, alignment, (float) xPos, (float) yPos, (float) zPos, (float) width, (float) height, Padding.NONE);
    }

    public Area(int xPos, int yPos, int zPos, int width, int height, Padding padding) {
        this(SCREEN, null, (float) xPos, (float) yPos, (float) zPos, (float) width, (float) height, padding);
    }

    public Area(@Nullable Alignment alignment, int xPos, int yPos, int zPos, int width, int height, Padding padding) {
        this(SCREEN, alignment, (float) xPos, (float) yPos, (float) zPos, (float) width, (float) height, padding);
    }

    public Area(@NotNull Area parent, int xPos, int yPos, int zPos, int width, int height) {
        this(parent, null, (float) xPos, (float) yPos, (float) zPos, (float) width, (float) height, Padding.NONE);
    }

    public Area(@NotNull Area parent, @Nullable Alignment alignment, int xPos, int yPos, int zPos, int width, int height) {
        this(parent, alignment, (float) xPos, (float) yPos, (float) zPos, (float) width, (float) height, Padding.NONE);
    }

    public Area(@NotNull Area parent, int xPos, int yPos, int zPos, int width, int height, Padding padding) {
        this(parent, null, (float) xPos, (float) yPos, (float) zPos, (float) width, (float) height, padding);
    }

    protected Area(Area parent, Alignment alignment, FloatSupplier xPos, FloatSupplier yPos, FloatSupplier zPos, FloatSupplier width, FloatSupplier height, Padding padding) {
        this.parent = parent;
        this.alignment = alignment;
        this.xPos = xPos;
        this.yPos = yPos;
        this.zPos = zPos;
        this.width = width;
        this.height = height;
        this.padding = padding;
    }

    // ==========================================
    // GETTER & SETTER
    // ==========================================

    public float getInnerWidth() {
        return this.width.getAsFloat() - this.padding.getLeft() - this.padding.getRight();
    }

    public void setInnerWidth(float width) {
        this.setWidth(width + this.padding.getLeft() + this.padding.getRight());
    }

    public float getInnerHeight() {
        return this.height.getAsFloat() - this.padding.getTop() - this.padding.getBottom();
    }

    public Area setInnerHeight(float height) {
        return this.setHeight(height + this.padding.getTop() + this.padding.getBottom());
    }

    public Vector3f getCenter() {
        return new Vector3f(this.getCenterX(), this.getCenterY(), this.getZ());
    }

    public float getCenterX() {
        return this.xPos.getAsFloat() + this.width.getAsFloat() / 2;
    }

    public float getCenterY() {
        return this.yPos.getAsFloat() + this.height.getAsFloat() / 2;
    }

    public float getZ() {
        return zPos.getAsFloat();
    }

    public Area setZ(float zPos) {
        this.zPos = () -> zPos;
        return this;
    }

    public float getXMax() {
        return this.xPos.getAsFloat() + this.width.getAsFloat();
    }

    public float getYMax() {
        return this.yPos.getAsFloat() + this.height.getAsFloat();
    }

    public Area setPosition(float xPos, float yPos, float zPos) {
        this.setX(xPos);
        this.setY(yPos);
        this.setZ(zPos);
        return this;
    }

    public boolean innerContains(float pX, float pY) {
        return pX >= this.getInnerX() && pX <= this.getInnerXMax() && pY >= this.getInnerY() && pY <= this.getInnerYMax();
    }

    public float getInnerX() {
        return this.xPos.getAsFloat() + this.padding.getLeft();
    }

    public float getInnerXMax() {
        return this.getInnerX() + this.getInnerWidth();
    }

    public float getInnerY() {
        return this.yPos.getAsFloat() + this.padding.getTop();
    }

    public float getInnerYMax() {
        return this.getInnerY() + this.getInnerHeight();
    }

    public float getWidth() {
        return this.width.getAsFloat();
    }

    public Area setWidth(float width) {
        this.width = () -> width;
        return this;
    }

    public Area setWidth(int width) {
        this.width = () -> (float) width;
        return this;
    }

    public Area setRelativeWidth(float relWidth) {
        this.width = () -> Mth.clamp(relWidth, 0, 1) * this.parent.getInnerWidth();
        return this;
    }

    public float getHeight() {
        return this.height.getAsFloat();
    }

    public Area setHeight(float height) {
        this.height = () -> height;
        return this;
    }

    public Area setHeight(int height) {
        this.height = () -> (float) height;
        return this;
    }

    public Area setRelativeHeight(float relHeight) {
        this.height = () -> Mth.clamp(relHeight, 0, 1) * this.parent.getInnerHeight();
        return this;
    }

    public Area moveX(float amount) {
        return this.setX(this.getX() - this.parent.getInnerX() + amount);
    }

    public float getX() {
        return this.xPos.getAsFloat();
    }

    public Area setX(float xPos) {
        this.xPos = () -> this.alignment.getXPos(this.parent, this.width.getAsFloat(), xPos);
        return this;
    }

    public Area moveY(float amount) {
        return this.setY(this.getY() - this.parent.getInnerY() + amount);
    }

    public float getY() {
        return this.yPos.getAsFloat();
    }

    public Area setY(float yPos) {
        this.yPos = () -> this.alignment.getYPos(this.parent, this.height.getAsFloat(), yPos);
        return this;
    }

    public boolean contains(float pX, float pY) {
        return pX >= this.xPos.getAsFloat() && pX <= this.xPos.getAsFloat() + this.width.getAsFloat() && pY >= this.yPos.getAsFloat() && pY <= this.yPos.getAsFloat() + this.height.getAsFloat();
    }

    public Area moveZ(float amount) {
        return this.setZ(this.zPos.getAsFloat() + amount);
    }

    public Area growX(int amount) {
        return this.setWidth(this.width.getAsFloat() + amount);
    }

    public Area growY(int amount) {
        return this.setHeight(this.height.getAsFloat() + amount);
    }

    public Area scaleX(float amount) {
        return this.setWidth(this.width.getAsFloat() * amount);
    }

    public Area scaleY(float amount) {
        return this.setHeight(this.height.getAsFloat() * amount);
    }

    public Area copy() {
        return new Area(this.parent, this.alignment, this.xPos, this.yPos, this.zPos, this.width, this.height, this.padding);
    }

    public Area setPadding(float padding) {
        this.padding = new Padding(padding);
        return this;
    }

    public Area setPadding(float leftRight, float topBottom) {
        this.padding = new Padding(leftRight, topBottom);
        return this;
    }

    public Area setPadding(float left, float right, float top, float bottom) {
        this.padding = new Padding(left, right, top, bottom);
        return this;
    }

    public ImmutableArea toImmutable() {
        return new ImmutableArea(this.parent, this.alignment, this.xPos, this.yPos, this.zPos, this.width, this.height, this.padding);
    }

    public Area toMutable() {
        return this;
    }

    public void set(Area other) {
        this.xPos = other.xPos;
        this.yPos = other.yPos;
        this.zPos = other.zPos;
        this.width = other.width;
        this.height = other.height;
        this.padding = other.padding;
    }
}
