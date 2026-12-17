package xluke44.xportal.model;

public enum Orientation {
    X_AXIS(0),
    Z_AXIS(90),
    HORIZONTAL(0);

    private final float yawOffset;

    Orientation(float yawOffset) {
        this.yawOffset = yawOffset;
    }

    public float getYawOffset() {
        return yawOffset;
    }
}
