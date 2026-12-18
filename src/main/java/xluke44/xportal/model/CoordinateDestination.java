package xluke44.xportal.model;

public final class CoordinateDestination {
    private static final CoordinateDestination INVALID = new CoordinateDestination();

    private final String worldName;
    private final double x;
    private final double y;
    private final double z;
    private final float yaw;
    private final float pitch;
    private final boolean valid;

    private CoordinateDestination() {
        worldName = null;
        x = 0.0;
        y = 0.0;
        z = 0.0;
        yaw = 0.0f;
        pitch = 0.0f;
        valid = false;
    }

    private CoordinateDestination(String worldName, double x, double y, double z, float yaw, float pitch) {
        this.worldName = worldName;
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.pitch = pitch;
        valid = true;
    }

    public static CoordinateDestination parse(String value, int maxX, int maxY, int maxZ) {
        if (value == null) {
            return INVALID;
        }
        String[] parts = value.split(";", -1);
        if (parts.length != 6 || parts[0].trim().isEmpty()) {
            return INVALID;
        }
        try {
            double rawX = Double.parseDouble(parts[1]);
            double rawY = Double.parseDouble(parts[2]);
            double rawZ = Double.parseDouble(parts[3]);
            float yaw = Float.parseFloat(parts[4]);
            float pitch = Float.parseFloat(parts[5]);
            if (!isFinite(rawX) || !isFinite(rawY) || !isFinite(rawZ)
                    || Float.isNaN(yaw) || Float.isInfinite(yaw)
                    || Float.isNaN(pitch) || Float.isInfinite(pitch)
                    || rawX < -((double) maxX) || rawX > maxX
                    || rawY < 0.0 || rawY > maxY
                    || rawZ < -((double) maxZ) || rawZ > maxZ) {
                return INVALID;
            }
            return new CoordinateDestination(parts[0], rawX + 0.5, rawY, rawZ + 0.5, yaw, pitch);
        } catch (NumberFormatException exception) {
            return INVALID;
        }
    }

    private static boolean isFinite(double value) {
        return !Double.isNaN(value) && !Double.isInfinite(value);
    }

    public boolean isValid() {
        return valid;
    }

    public String getWorldName() {
        return worldName;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getZ() {
        return z;
    }

    public float getYaw() {
        return yaw;
    }

    public float getPitch() {
        return pitch;
    }
}
