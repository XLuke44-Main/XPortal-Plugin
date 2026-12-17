# XPortal

XPortal is a portal plugin for **Minecraft Beta 1.7.3**, designed for **[Project Hephaestus](https://github.com/XLuke44-Main/Project-Hephaestus).**

It allows players to travel between locations and worlds by walking through custom portals. Portals can be connected to other portals or configured to send players directly to specific coordinates.

## Portals

Each portal occupies a selected area in the world. When a player enters that area, they are automatically teleported to the portal's destination.

XPortal supports two destination types:

- **PORTAL** – Connects a portal to another portal.
- **COORD** – Sends players to specific coordinates in a chosen world, with a defined direction and view angle.

### Portal orientation

Every portal has a front and a back. The side from which a player enters determines which direction they face after travelling:

- Entering from the front: players arrive facing the front.
- Entering from the back: players arrive facing the back.

## Creating portals

1. Use `/xportal wand` to get the selection tool.
2. Left-click one corner of the area.
3. Right-click the opposite corner.

Once the area is selected, create your portal:

```text
/xportal create <name> <triggerID> <PORTAL|COORD> <destination>
```

The arguments are:

- `name` – The name of the new portal.
- `triggerID` – The trigger ID for the portal.
- `PORTAL|COORD` – The type of destination.
- `destination` – Either the name of another registered portal or a set of coordinates.

### Connecting portals

To connect two portals, use `PORTAL` as the destination type and provide the name of an existing portal.

For example:

```text
/xportal create spawn 1 PORTAL nether
```

This creates a portal named `spawn` that sends players to the portal named `nether`.

### Using coordinates

To send players directly to a location, use `COORD` as the destination type.

The destination must use the following format:

```text
WORLD;X;Y;Z;YAW;PITCH
```

Where:

- `WORLD` – The name of the destination world.
- `X;Y;Z` – The destination coordinates.
- `YAW` – The horizontal direction the player will face.
- `PITCH` – The vertical viewing angle.

## Commands

| Command | Description |
| --- | --- |
| `/xportal wand` | Gives you the portal selection tool. |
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

It contains limits for the maximum coordinates allowed when creating portals and setting destinations.

Default configuration:

```yaml
max-z: 12550821
max-x: 12550821
max-y: 128
```
These limits help prevent portals from using extreme coordinates that could cause the game to crash.

The default horizontal limits are set around the coordinates where the far lands begin to generate.

## Portal data

Registered portals are stored in:

```text
plugins/XPortal/portals.json
```

Portal data is loaded automatically when the server starts and saved whenever a portal is created or removed.

## Permissions

| Permission | Description | Default |
| --- | --- | --- |
| `xportal.admin` | Allows portal management. | Operators |
| `xportal.public` | Allows access to the version and credits commands. | Everyone |
