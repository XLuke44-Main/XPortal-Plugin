# XPortal

XPortal is a [Project Hephaestus](https://github.com/XLuke44-Main/Project-Hephaestus) portal plugin for **Minecraft Beta 1.7.3**.

## Portals

Every portal is defined by a selected area. When a player enters a triggerID block within that area, they are teleported to the portal's destination.

There are two types of destinations:

- **PORTAL** – Links to another registered portal.
- **COORD** – Teleports players to specific coordinates in a chosen world.

### Orientation

Each portal has a front and a back. The side from which a player enters determines which way they face after teleporting:

- Entering from the front: players arrive facing the front.
- Entering from the back: players arrive facing the back.

## Creating portals

1. Use `/xportal wand` to obtain the selection tool.
2. Left-click one corner of the area, then right-click the opposite corner to select the portal region.
3. Once an area has been selected, create a portal using:

```text
/xportal create <name> <triggerID> <PORTAL|COORD> <destination>
```

| Argument | Description |
| --- | --- |
| `name` | Name of the portal. |
| `triggerID` | Block ID that triggers teleportation when entered. |
| `PORTAL|COORD` | Destination type. |
| `destination` | Name of another registered portal or a coordinate destination. |

### Linking portals

To link two portals, use `PORTAL` as the destination type and provide the name of an existing portal.

```text
/xportal create portal1 0 PORTAL portal2
```

This creates a portal named `portal1` that leads to the portal named `portal2`. Its trigger ID is `0` (aka AIR), so players are teleported when they enter any air block within that portal's region.

### Coordinate destinations

To send players directly to a location, use `COORD` as the destination type.

The destination must follow this format:

```text
WORLD;X;Y;Z;YAW;PITCH
```

| Value | Description |
| --- | --- |
| `WORLD` | Name of the destination world. |
| `X;Y;Z` | Destination coordinates. |
| `YAW` | Horizontal direction the player will face. |
| `PITCH` | Vertical viewing angle. |

## Chunk loading

Since version **1.0.4**, chunks containing XPortal portals and their destination locations will always remain loaded.

## Commands

| Command | Description |
| --- | --- |
| `/xportal wand` | Gives the portal selection tool. |
| `/xportal create` | Creates a portal in the selected area. |
| `/xportal list` | Lists all registered portals. |
| `/xportal remove` | Removes a portal. |
| `/xportal delete` | Removes a portal. |
| `/xportal version` | Displays the plugin version. |
| `/xportal credits` | Displays the plugin credits. |

## Configuration

The configuration file is located at:

```text
plugins/XPortal/config.yml
```

It defines the maximum X, Y and Z coordinates allowed when creating portals and setting destinations.

Default configuration:

```yaml
max-z: 12550821
max-x: 12550821
max-y: 128
```

These limits prevent portals from using extreme coordinates that could cause the game to crash. 
The default horizontal limits are set around the coordinates where the Far Lands begin to generate.

## Portal data

Portals are stored in:

```text
plugins/XPortal/portals.json
```

Portal data is loaded automatically when the server starts and saved whenever a portal is created or removed.

## Permissions

| Permission | Description | Default |
| --- | --- | --- |
| `xportal.admin` | Allows portal management. | Operators |
| `xportal.public` | Allows access to the version and credits commands. | Everyone |
