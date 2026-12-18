package xluke44.xportal.model;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class Portal {
    private static final int AIR_ID = Material.AIR.getId();
    private static final int PORTAL_ID = Material.PORTAL.getId();
    private static final int WATER_ID = Material.WATER.getId();
    private static final int STATIONARY_WATER_ID = Material.STATIONARY_WATER.getId();
    private static final int LAVA_ID = Material.LAVA.getId();
    private static final int STATIONARY_LAVA_ID = Material.STATIONARY_LAVA.getId();
    private static final double PLAYER_HALF_WIDTH = 0.3;
    private static final double PLAYER_HEIGHT = 1.8;
    private static final double COLLISION_EPSILON = 0.001;

    private String name;
    private String worldName;
    private int minX;
    private int minY;
    private int minZ;
    private int maxX;
    private int maxY;
    private int maxZ;
    private int triggerId;
    private Orientation orientation;
    private Float facingYaw;
    private DestinationType destType;
    private String destination;

    public Portal() {
    }

    public Portal(String name, Location p1, Location p2, int triggerId,
                  DestinationType destType, String destination) {
        this(name, p1, p2, triggerId, destType, destination, null);
    }

    public Portal(String name, Location p1, Location p2, int triggerId,
                  DestinationType destType, String destination, Location creatorLocation) {
        this.name = name;
        this.worldName = p1.getWorld().getName();
        this.minX = Math.min(p1.getBlockX(), p2.getBlockX());
        this.minY = Math.min(p1.getBlockY(), p2.getBlockY());
        this.minZ = Math.min(p1.getBlockZ(), p2.getBlockZ());
        this.maxX = Math.max(p1.getBlockX(), p2.getBlockX());
        this.maxY = Math.max(p1.getBlockY(), p2.getBlockY());
        this.maxZ = Math.max(p1.getBlockZ(), p2.getBlockZ());
        this.triggerId = triggerId;
        this.destType = destType;
        this.destination = destination;
        calculateOrientation();
        calculateFacing(creatorLocation);
    }

    private void calculateFacing(Location creatorLocation) {
        if (creatorLocation == null || creatorLocation.getWorld() == null
                || !worldName.equals(creatorLocation.getWorld().getName())
                || orientation == Orientation.HORIZONTAL) {
            return;
        }

        if (orientation == Orientation.X_AXIS) {
            double side = creatorLocation.getZ() - (minZ + maxZ + 1.0) * 0.5;
            if (Math.abs(side) < 0.000001) {
                side = -Math.cos(Math.toRadians(creatorLocation.getYaw()));
            }
            facingYaw = side >= 0.0 ? 0.0f : 180.0f;
        } else {
            double side = creatorLocation.getX() - (minX + maxX + 1.0) * 0.5;
            if (Math.abs(side) < 0.000001) {
                side = Math.sin(Math.toRadians(creatorLocation.getYaw()));
            }
            facingYaw = side >= 0.0 ? -90.0f : 90.0f;
        }
    }

    private void calculateOrientation() {
        int dx = maxX - minX;
        int dy = maxY - minY;
        int dz = maxZ - minZ;
        if (dy <= dx && dy <= dz) {
            orientation = Orientation.HORIZONTAL;
        } else if (dx <= dz) {
            orientation = Orientation.Z_AXIS;
        } else {
            orientation = Orientation.X_AXIS;
        }
    }

    public boolean isWithinBounds(int xLimit, int yLimit, int zLimit) {
        return minX <= maxX && minY <= maxY && minZ <= maxZ
                && minX >= -xLimit && maxX <= xLimit
                && minY >= 0 && maxY <= yLimit
                && minZ >= -zLimit && maxZ <= zLimit;
    }

    public boolean contains(Location location) {
        if (!location.getWorld().getName().equals(worldName)) {
            return false;
        }
        return containsBlock(location.getBlockX(), location.getBlockY(), location.getBlockZ());
    }

    public boolean containsBlock(int x, int y, int z) {
        return x >= minX && x <= maxX
                && y >= minY && y <= maxY
                && z >= minZ && z <= maxZ;
    }

    public Location getSafeSpawnPoint(World world) {
        if (world == null) {
            return null;
        }

        Orientation portalOrientation = getOrientation();
        if (portalOrientation == Orientation.HORIZONTAL) {
            int innerMinX = innerMinimum(minX, maxX);
            int innerMaxX = innerMaximum(minX, maxX);
            int innerMinZ = innerMinimum(minZ, maxZ);
            int innerMaxZ = innerMaximum(minZ, maxZ);
            if (innerMinX > innerMaxX || innerMinZ > innerMaxZ) {
                return null;
            }

            int planeY = findHorizontalPlane(world, innerMinX, innerMaxX, innerMinZ, innerMaxZ);
            SpawnArea opening = SpawnArea.horizontal(innerMinX, innerMaxX, innerMinZ, innerMaxZ, planeY);
            List<Double> xPositions = centeredBlockPositions(innerMinX, innerMaxX);
            List<Double> zPositions = centeredBlockPositions(innerMinZ, innerMaxZ);

            for (double x : xPositions) {
                for (double z : zPositions) {

                    Double feetY = getGroundSurfaceY(world, x, z, planeY);
                    if (feetY != null && feetY <= planeY + 1.0 + COLLISION_EPSILON
                            && hasPlayerClearance(world, x, feetY, z, opening)) {
                        return new Location(world, x, feetY, z);
                    }


                    if (isPassablePortalPlane(world, x, planeY, z)) {
                        Double groundY = getGroundSurfaceY(world, x, z, planeY - 1);
                        if (groundY != null && groundY <= planeY + COLLISION_EPSILON
                                && hasPlayerClearance(world, x, groundY, z, opening)) {
                            return new Location(world, x, groundY, z);
                        }
                    }
                }
            }
            return null;
        }

        boolean widthAlongX = portalOrientation == Orientation.X_AXIS;
        int innerMinWidth = widthAlongX ? innerMinimum(minX, maxX) : innerMinimum(minZ, maxZ);
        int innerMaxWidth = widthAlongX ? innerMaximum(minX, maxX) : innerMaximum(minZ, maxZ);
        int normalMin = widthAlongX ? minZ : minX;
        int normalMax = widthAlongX ? maxZ : maxX;


        int innerMaxY = innerMaximum(minY, maxY);
        if (innerMinWidth > innerMaxWidth) {
            return null;
        }
        List<Integer> apertureBottoms = new ArrayList<>();
        if (hasOpenBottomRow(world, widthAlongX,
                innerMinWidth, innerMaxWidth, normalMin, normalMax)) {
            apertureBottoms.add(minY);
        }
        int conventionalBottom = innerMinimum(minY, maxY);
        if (!apertureBottoms.contains(conventionalBottom)) {
            apertureBottoms.add(conventionalBottom);
        }

        List<Double> widthPositions = centeredBlockPositions(innerMinWidth, innerMaxWidth);
        for (int innerMinY : apertureBottoms) {
            if (innerMinY > innerMaxY) {
                continue;
            }
            List<PlanePosition> normalPositions = verticalPlanePositions(world, widthAlongX,
                    innerMinWidth, innerMaxWidth, innerMinY, innerMaxY, normalMin, normalMax);


            int supportY = innerMinY - 1;
            for (double width : widthPositions) {
                for (PlanePosition normalPosition : normalPositions) {
                    double normal = normalPosition.coordinate;
                    double x = widthAlongX ? width : normal;
                    double z = widthAlongX ? normal : width;
                    Double feetY = getGroundSurfaceY(world, x, z, supportY);
                    if (feetY == null || feetY > innerMinY + COLLISION_EPSILON) {
                        continue;
                    }


                    SpawnArea opening = SpawnArea.vertical(widthAlongX,
                            innerMinWidth, innerMaxWidth, feetY, innerMaxY + 1.0,
                            normalMin, normalMax);
                    if (hasPlayerClearance(world, x, feetY, z, opening)) {
                        return new Location(world, x, feetY, z);
                    }
                }
            }
        }
        return null;
    }


    private boolean hasOpenBottomRow(World world, boolean widthAlongX,
                                     int widthMin, int widthMax,
                                     int normalMin, int normalMax) {
        for (int normal = normalMin; normal <= normalMax; normal++) {
            boolean rowOpen = true;
            for (int width = widthMin; width <= widthMax; width++) {
                int x = widthAlongX ? width : normal;
                int z = widthAlongX ? normal : width;
                int typeId = world.getBlockTypeIdAt(x, minY, z);
                if (typeId != triggerId && typeId != PORTAL_ID && !isNonBlockingBlock(typeId)) {
                    rowOpen = false;
                    break;
                }
            }
            if (rowOpen) {
                return true;
            }
        }
        return false;
    }

    private int findHorizontalPlane(World world, int innerMinX, int innerMaxX,
                                    int innerMinZ, int innerMaxZ) {
        int bestY = minY + (maxY - minY) / 2;
        int bestScore = -1;
        int bestDistance = Integer.MAX_VALUE;
        int middle = minY + (maxY - minY) / 2;

        for (int y = minY; y <= maxY; y++) {
            int score = 0;
            for (int x = innerMinX; x <= innerMaxX; x++) {
                for (int z = innerMinZ; z <= innerMaxZ; z++) {
                    score += openingBlockScore(world.getBlockTypeIdAt(x, y, z));
                }
            }
            int distance = Math.abs(y - middle);
            if (score > bestScore || (score == bestScore && distance < bestDistance)) {
                bestScore = score;
                bestDistance = distance;
                bestY = y;
            }
        }
        return bestY;
    }


    private List<PlanePosition> verticalPlanePositions(World world, boolean widthAlongX,
                                                       int widthMin, int widthMax,
                                                       int innerMinY, int innerMaxY,
                                                       int normalMin, int normalMax) {
        double middle = blockCenter(normalMin, normalMax);
        List<PlanePosition> positions = new ArrayList<>(normalMax - normalMin + 3);
        for (int normal = normalMin; normal <= normalMax; normal++) {
            double coordinate = normal + 0.5;
            int score = verticalPlaneScore(world, widthAlongX, widthMin, widthMax,
                    innerMinY, innerMaxY, normal);
            positions.add(new PlanePosition(coordinate, score, Math.abs(coordinate - middle)));
        }
        Collections.sort(positions, new Comparator<PlanePosition>() {
            @Override
            public int compare(PlanePosition first, PlanePosition second) {
                if (first.score != second.score) {
                    return Integer.compare(second.score, first.score);
                }
                return Double.compare(first.distance, second.distance);
            }
        });

        positions.add(new PlanePosition(normalMin - 0.5, 0, Double.MAX_VALUE));
        positions.add(new PlanePosition(normalMax + 1.5, 0, Double.MAX_VALUE));
        return positions;
    }

    private int verticalPlaneScore(World world, boolean widthAlongX, int widthMin, int widthMax,
                                   int innerMinY, int innerMaxY, int normal) {
        int score = 0;
        for (int y = innerMinY; y <= innerMaxY; y++) {
            for (int width = widthMin; width <= widthMax; width++) {
                int x = widthAlongX ? width : normal;
                int z = widthAlongX ? normal : width;
                score += openingBlockScore(world.getBlockTypeIdAt(x, y, z));
            }
        }
        return score;
    }

    private int openingBlockScore(int typeId) {
        if (typeId == triggerId && triggerId != AIR_ID) {
            return 100;
        }
        if (typeId == PORTAL_ID) {
            return 10;
        }
        return isNonBlockingBlock(typeId) ? 1 : 0;
    }

    private List<Double> centeredBlockPositions(int minimum, int maximum) {
        List<Double> positions = new ArrayList<>();
        double center = blockCenter(minimum, maximum);
        positions.add(center);
        for (int block = minimum; block <= maximum; block++) {
            double position = block + 0.5;
            if (Math.abs(position - center) > 0.000001) {
                positions.add(position);
            }
        }
        Collections.sort(positions, new Comparator<Double>() {
            @Override
            public int compare(Double first, Double second) {
                return Double.compare(Math.abs(first - center), Math.abs(second - center));
            }
        });
        return positions;
    }

    private static int innerMinimum(int minimum, int maximum) {
        return maximum - minimum >= 2 ? minimum + 1 : minimum;
    }

    private static int innerMaximum(int minimum, int maximum) {
        return maximum - minimum >= 2 ? maximum - 1 : maximum;
    }

    private static double blockCenter(int minimum, int maximum) {
        return (minimum + maximum + 1) / 2.0;
    }

    private static final class PlanePosition {
        private final double coordinate;
        private final int score;
        private final double distance;

        private PlanePosition(double coordinate, int score, double distance) {
            this.coordinate = coordinate;
            this.score = score;
            this.distance = distance;
        }
    }


    private Double getGroundSurfaceY(World world, double x, double z, int supportY) {
        int blockMinX = (int) Math.floor(x - PLAYER_HALF_WIDTH + COLLISION_EPSILON);
        int blockMaxX = (int) Math.floor(x + PLAYER_HALF_WIDTH - COLLISION_EPSILON);
        int blockMinZ = (int) Math.floor(z - PLAYER_HALF_WIDTH + COLLISION_EPSILON);
        int blockMaxZ = (int) Math.floor(z + PLAYER_HALF_WIDTH - COLLISION_EPSILON);
        Double commonSurface = null;

        for (int xBlock = blockMinX; xBlock <= blockMaxX; xBlock++) {
            for (int zBlock = blockMinZ; zBlock <= blockMaxZ; zBlock++) {
                double surfaceY = getBlockTopSurfaceY(world, xBlock, supportY, zBlock);
                if (Double.isNaN(surfaceY)) {
                    return null;
                }
                if (commonSurface == null) {
                    commonSurface = surfaceY;
                } else if (Math.abs(commonSurface - surfaceY) > COLLISION_EPSILON) {
                    return null;
                }
            }
        }
        return commonSurface;
    }

    private double getBlockTopSurfaceY(World world, int x, int y, int z) {
        int typeId = world.getBlockTypeIdAt(x, y, z);
        if (typeId == AIR_ID || typeId == WATER_ID || typeId == STATIONARY_WATER_ID
                || typeId == LAVA_ID || typeId == STATIONARY_LAVA_ID) {
            return Double.NaN;
        }

        switch (typeId) {
            case 44: 
            case 126:
                return y + (((world.getBlockAt(x, y, z).getData() & 0x8) != 0) ? 1.0 : 0.5);
            case 43:
            case 125:
                return y + 1.0;
            case 60:
                return y + 0.9375;
            case 70:
            case 72:
            case 147:
            case 148:
            case 171:
                return y + 0.0625;
            case 111:
                return y + 0.09375;
            case 88:
                return y + 0.875;
            case 78:
                return y + (((world.getBlockAt(x, y, z).getData() & 0x7) + 1) / 8.0);
            case 53:
            case 67:
                return ((world.getBlockAt(x, y, z).getData() & 0x4) != 0) ? y + 1.0 : Double.NaN;
            case 96:
                byte data = world.getBlockAt(x, y, z).getData();
                if ((data & 0x4) != 0) {
                    return Double.NaN;
                }
                return y + (((data & 0x8) != 0) ? 1.0 : 0.1875);
            case 26:
                return y + 0.5625;
            case 92:
                return y + 0.4375;
            case 116:
                return y + 0.75;
            case 120:
                return y + 0.8125;
            default:
                if (isNonBlockingBlock(typeId)) {
                    return Double.NaN;
                }
                return y + 1.0;
        }
    }

    private boolean isPassablePortalPlane(World world, double x, int planeY, double z) {
        int blockMinX = (int) Math.floor(x - PLAYER_HALF_WIDTH + COLLISION_EPSILON);
        int blockMaxX = (int) Math.floor(x + PLAYER_HALF_WIDTH - COLLISION_EPSILON);
        int blockMinZ = (int) Math.floor(z - PLAYER_HALF_WIDTH + COLLISION_EPSILON);
        int blockMaxZ = (int) Math.floor(z + PLAYER_HALF_WIDTH - COLLISION_EPSILON);

        for (int xBlock = blockMinX; xBlock <= blockMaxX; xBlock++) {
            for (int zBlock = blockMinZ; zBlock <= blockMaxZ; zBlock++) {
                int typeId = world.getBlockTypeIdAt(xBlock, planeY, zBlock);
                if (!isNonBlockingBlock(typeId)) {
                    return false;
                }
            }
        }
        return true;
    }

    private boolean hasPlayerClearance(World world, double x, double y, double z, SpawnArea opening) {
        double bodyMinX = x - PLAYER_HALF_WIDTH;
        double bodyMaxX = x + PLAYER_HALF_WIDTH;
        double bodyMinY = y;
        double bodyMaxY = y + PLAYER_HEIGHT;
        double bodyMinZ = z - PLAYER_HALF_WIDTH;
        double bodyMaxZ = z + PLAYER_HALF_WIDTH;

        if (!opening.containsPlayer(bodyMinX, bodyMaxX, bodyMinY, bodyMaxY, bodyMinZ, bodyMaxZ)) {
            return false;
        }

        int blockMinX = (int) Math.floor(bodyMinX + 0.000001);
        int blockMaxX = (int) Math.floor(bodyMaxX - 0.000001);
        int blockMinY = (int) Math.floor(bodyMinY + 0.000001);
        int blockMaxY = (int) Math.floor(bodyMaxY - 0.000001);
        int blockMinZ = (int) Math.floor(bodyMinZ + 0.000001);
        int blockMaxZ = (int) Math.floor(bodyMaxZ - 0.000001);

        for (int xBlock = blockMinX; xBlock <= blockMaxX; xBlock++) {
            for (int yBlock = blockMinY; yBlock <= blockMaxY; yBlock++) {
                for (int zBlock = blockMinZ; zBlock <= blockMaxZ; zBlock++) {
                    int typeId = world.getBlockTypeIdAt(xBlock, yBlock, zBlock);
                    if (typeId == triggerId && triggerId != AIR_ID) {
                        if (opening.containsTriggerBlock(xBlock, yBlock, zBlock)) {
                            continue;
                        }
                        return false;
                    }
                    if (isNonBlockingBlock(typeId)) {
                        continue;
                    }
                    double blockTop = getBlockTopSurfaceY(world, xBlock, yBlock, zBlock);
                    if (!Double.isNaN(blockTop) && blockTop <= bodyMinY + COLLISION_EPSILON) {
                        continue;
                    }
                    return false;
                }
            }
        }
        return true;
    }

    private boolean isNonBlockingBlock(int typeId) {
        if (typeId == AIR_ID || typeId == PORTAL_ID || typeId == WATER_ID
                || typeId == STATIONARY_WATER_ID) {
            return true;
        }
        switch (typeId) {
            case 6:
            case 27:
            case 28:
            case 30:
            case 31:
            case 32:
            case 37:
            case 38:
            case 39:
            case 40:
            case 50:
            case 51:
            case 55:
            case 59:
            case 63:
            case 65:
            case 66:
            case 68:
            case 69:
            case 70:
            case 72:
            case 75:
            case 76:
            case 77:
            case 78:
            case 83:
            case 93:
            case 94:
                return true;
            default:
                return false;
        }
    }

    private static final class SpawnArea {
        private final boolean horizontal;
        private final boolean widthAlongX;
        private final int minX;
        private final int maxX;
        private final double minY;
        private final double maxY;
        private final int minZ;
        private final int maxZ;
        private final int planeY;

        private SpawnArea(boolean horizontal, boolean widthAlongX,
                          int minX, int maxX, double minY, double maxY,
                          int minZ, int maxZ, int planeY) {
            this.horizontal = horizontal;
            this.widthAlongX = widthAlongX;
            this.minX = minX;
            this.maxX = maxX;
            this.minY = minY;
            this.maxY = maxY;
            this.minZ = minZ;
            this.maxZ = maxZ;
            this.planeY = planeY;
        }

        private static SpawnArea horizontal(int minX, int maxX, int minZ, int maxZ, int planeY) {
            return new SpawnArea(true, false, minX, maxX, 0, 0, minZ, maxZ, planeY);
        }

        private static SpawnArea vertical(boolean widthAlongX, int widthMin, int widthMax,
                                          double minY, double maxY, int normalMin, int normalMax) {
            int minX = widthAlongX ? widthMin : normalMin;
            int maxX = widthAlongX ? widthMax : normalMax;
            int minZ = widthAlongX ? normalMin : widthMin;
            int maxZ = widthAlongX ? normalMax : widthMax;
            return new SpawnArea(false, widthAlongX, minX, maxX, minY, maxY, minZ, maxZ, 0);
        }

        private boolean containsPlayer(double bodyMinX, double bodyMaxX,
                                       double bodyMinY, double bodyMaxY,
                                       double bodyMinZ, double bodyMaxZ) {
            if (horizontal) {
                return inside(bodyMinX, bodyMaxX, minX, maxX)
                        && inside(bodyMinZ, bodyMaxZ, minZ, maxZ);
            }
            boolean fitsAcrossOpening = widthAlongX
                    ? inside(bodyMinX, bodyMaxX, minX, maxX)
                    : inside(bodyMinZ, bodyMaxZ, minZ, maxZ);
            return fitsAcrossOpening && insideCoordinateRange(bodyMinY, bodyMaxY, minY, maxY);
        }

        private boolean containsTriggerBlock(int x, int y, int z) {
            if (x < minX || x > maxX || z < minZ || z > maxZ) {
                return false;
            }
            return horizontal ? y == planeY : y >= minY && y < maxY;
        }

        private boolean inside(double bodyMinimum, double bodyMaximum, int blockMinimum, int blockMaximum) {
            double openingMinimum = blockMinimum;
            double openingMaximum = blockMaximum + 1.0 - COLLISION_EPSILON;
            return bodyMinimum >= openingMinimum && bodyMaximum <= openingMaximum;
        }

        private boolean insideCoordinateRange(double bodyMinimum, double bodyMaximum,
                                              double openingMinimum, double openingMaximum) {
            return bodyMinimum >= openingMinimum - COLLISION_EPSILON
                    && bodyMaximum <= openingMaximum - COLLISION_EPSILON;
        }
    }

    public String getName() {
        return name;
    }

    public String getWorldName() {
        return worldName;
    }

    public int getMinX() {
        return minX;
    }

    public int getMinY() {
        return minY;
    }

    public int getMinZ() {
        return minZ;
    }

    public int getMaxX() {
        return maxX;
    }

    public int getMaxY() {
        return maxY;
    }

    public int getMaxZ() {
        return maxZ;
    }

    public int getTriggerId() {
        return triggerId;
    }

    public DestinationType getDestType() {
        return destType;
    }

    public String getDestination() {
        return destination;
    }

    public Orientation getOrientation() {
        return orientation == null ? detectOrientation() : orientation;
    }

    public float getFacingYaw() {
        return facingYaw == null || Float.isNaN(facingYaw) || Float.isInfinite(facingYaw)
                ? getOrientation().getYawOffset() : facingYaw;
    }

    private Orientation detectOrientation() {
        int dx = maxX - minX;
        int dy = maxY - minY;
        int dz = maxZ - minZ;
        if (dy <= dx && dy <= dz) {
            return Orientation.HORIZONTAL;
        }
        return dx <= dz ? Orientation.Z_AXIS : Orientation.X_AXIS;
    }
}
