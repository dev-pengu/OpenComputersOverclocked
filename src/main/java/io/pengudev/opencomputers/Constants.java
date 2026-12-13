package io.pengudev.opencomputers;

import net.minecraft.resources.ResourceLocation;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class Constants {

    public static final String MOD_ID = "oc_overclocked";
    public static final String MOD_NAME = "OpenComputers: Overclocked";
    public static final boolean SEND_BUGS = true;
    public static final String BUG_REPORT_URL = "https://bug-report-relay.pengudev.workers.dev/v1/projects/oc_overclocked/reports";
    public static final String DISCORD_INVITE_URL = "https://discord.gg/bRBsXf74Rx";

    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class DeviceInfo {

        public static final String DEFAULT_VENDOR = "MightyPirates GmbH & Co. KG";
        public static final String SCUMMTECH = "Scummtech, Inc.";
    }

    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class Model {

        public static final float TRIM_OFFSET = 0.005f;
        public static final float RECESS_DEPTH = 1;
        public static final int[] CASE_FRONT_RECESS = { 2, 2, 14, 12 };
        public static final float KEY_HEIGHT = 0.5f;
    }

    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class ErrorMessage {

        public static final String ALREADY_MOVING = "already moving";
        public static final String BAD_BYTE_LIST = "bad argument #1 (list of bytes expected)";
        public static final String BAD_FILE_DESCRIPTOR = "bad file descriptor";
        public static final String BAD_NUMBER_FIELD = "bad field %s (number expected)";
        public static final String BOILER_NOT_FORMED = "boiler is not formed";
        public static final String CANNOT_ASSEMBLE_TRAIN = "failed to assemble train";
        public static final String CANNOT_CONSUME_ITEM = "could not consume item";
        public static final String CANNOT_DISASSEMBLE_TRAIN = "could not disassemble train";
        public static final String CANNOT_ENTER_ASSEMBLY_MODE = "failed to enter assembly mode";
        public static final String CANNOT_EXIT_ASSEMBLY_MODE = "failed to exit assembly mode";
        public static final String CANNOT_EXTRACT_EXPERIENCE = "could not extract experience from item";
        public static final String CANNOT_REACH = "cannot-reach";
        public static final String CANNOT_SET_STATION_NAME = "could not set station name";
        public static final String COMMAND_BLOCKS_DISABLED = "command blocks are disabled";
        public static final String CONNECTION_LOST = "connection lost";
        public static final String COUNT_EXCEEDS_LIMIT = "count for item %s exceeds 256";
        public static final String DATA_SIZE_LIMIT_EXCEEDED = "data size limit exceeded";
        public static final String DIFFERENT_FUEL_QUEUED = "different fuel type already queued";
        public static final String DIMENSION_BLACKLISTED = "this dimension is blacklisted";
        public static final String DOES_NOT_SUPPORT_LABELING = "drive does not support labeling";
        public static final String DRIVE_IS_EMPTY = "drive is empty";
        public static final String EMPTY_BLOCK = "empty block";
        public static final String EMPTY_SCHEDULE = "schedule must have at least one entry";
        public static final String EXPECTED_AES_KEY = "expected a 128-bit AES key";
        public static final String FIELD_OUT_OF_RANGE = "field %s must be in range %s-%s";
        public static final String FILTER_NOT_TABLE = "filter must be a table";
        public static final String HTTP_UNAVAILABLE = "http requests are unavailable";
        public static final String IMPOSSIBLE_MOVE = "impossible move";
        public static final String INCOMPATIBLE_OR_NO_FLUID = "incompatible or no fluid";
        public static final String INCOMPATIBLE_OR_NO_SPACE = "incompatible or no space";
        public static final String INCORRECT_CHECKSUM = "incorrect checksum";
        public static final String INTERNET_UNAVAILABLE = "internet access is unavailable";
        public static final String INTERVAL_IS_EMPTY = "interval is empty";
        public static final String INVALID_ADDRESS = "invalid address";
        public static final String INVALID_BEEP_FREQUENCY = "invalid frequency, must be in [20, 2000]";
        public static final String INVALID_BUFFER_INDEX = "invalid buffer index";
        public static final String INVALID_COLOR = "invalid color";
        public static final String INVALID_CONTROL_SETTING = "invalid control setting";
        public static final String INVALID_COUNT = "invalid count";
        public static final String INVALID_DATABASE_ENTRY = "invalid database entry";
        public static final String INVALID_DIRECTION = "invalid direction";
        public static final String INVALID_FREQUENCY = "invalid frequency";
        public static final String INVALID_ITEM_AT_INDEX = "invalid item at index: %s";
        public static final String INVALID_KEY_LENGTH = "invalid key length, must be 256 or 384";
        public static final String INVALID_KEY_TYPE = "invalid key type, must be ec-public or ec-private";
        public static final String INVALID_MAP = "invalid map";
        public static final String INVALID_MATCH_MODE = "invalid match mode: %s, expected 'exact', 'contained' or 'contains'";
        public static final String INVALID_MODE = "invalid mode";
        public static final String INVALID_OFFSET = "invalid offset, not in a usable sector";
        public static final String INVALID_PALETTE_INDEX = "invalid palette index";
        public static final String INVALID_PITCH = "invalid pitch";
        public static final String INVALID_PORT = "invalid port number";
        public static final String INVALID_RANDOM_LENGTH = "length must be in range [1..1024]";
        public static final String INVALID_REQUEST_COUNT = "_requestCount must be a positive number or nil for no limit";
        public static final String INVALID_SIDE = "invalid side";
        public static final String INVALID_SLOT = "invalid slot";
        public static final String INVALID_TANK_INDEX = "invalid tank index";
        public static final String INVALID_THRESHOLD = "invalid threshold";
        public static final String INVALID_WARE_ENTRY = "table or nil expected for each item entry";
        public static final String INVENTORY_IS_GONE = "inventory is gone";
        public static final String IN_ASSEMBLY_MODE = "station must not be in assembly mode";
        public static final String IS_RUNNING = "is running";
        public static final String LOCATION_OUT_OF_BOUNDS = "location out of bounds";
        public static final String MAX_LEVEL = "max level";
        public static final String MODEL_INVALID = "model invalid";
        public static final String MODEL_TOO_COMPLEX = "model too complex";
        public static final String NOTE_BLOCK_IS_GONE = "note block is gone";
        public static final String NOTHING_SELECTED = "nothing selected";
        public static final String NOT_ALLOWED = "not allowed";
        public static final String NOT_ALLOWED_IN_SLOT = "not allowed in that slot";
        public static final String NOT_A_DATABASE = "not a database";
        public static final String NOT_A_FLUID_CONTAINER = "item is not a fluid container";
        public static final String NOT_A_SCREEN = "not a screen";
        public static final String NOT_A_SHOP = "table cloth is not a shop";
        public static final String NOT_CONNECTED_TO_NETWORK = "not connected to a network";
        public static final String NOT_ENABLED_IN_CONFIG = "not enabled in config";
        public static final String NOT_ENOUGH_ENERGY = "not enough energy";
        public static final String NOT_ENOUGH_MEMORY = "not enough memory";
        public static final String NOT_ENOUGH_SPACE = "not enough space";
        public static final String NOT_ENOUGH_VIDEO_MEMORY = "not enough video memory";
        public static final String NOT_FUEL = "selected slot does not contain fuel";
        public static final String NOT_IN_ASSEMBLY_MODE = "station must be in assembly mode";
        public static final String NOT_SUPPORTED = "not supported";
        public static final String NO_BUFFER_AT_INDEX = "no buffer at index";
        public static final String NO_INVENTORY = "no inventory";
        public static final String NO_ITEM = "no item";
        public static final String NO_ITEM_REPRESENTATION = "block has no registered item representation";
        public static final String NO_MATCHING_PART = "no matching part on that side";
        public static final String NO_MOD_BUS = "no mod bus on that side";
        public static final String NO_NETWORK = "no network";
        public static final String NO_NODE_FOUND = "no node found at this position";
        public static final String NO_SCHEDULE = "train doesn't have a schedule";
        public static final String NO_SCREEN = "no screen";
        public static final String NO_SIGN = "no sign";
        public static final String NO_SIGNAL = "no signal";
        public static final String NO_SUCH_COMPONENT = "no such component";
        public static final String NO_SUCH_CPU = "no such cpu";
        public static final String NO_SUCH_WORLD = "no such world";
        public static final String NO_TAG_BUS = "no tag bus on that side";
        public static final String NO_TANK = "no tank";
        public static final String NO_TANK_SELECTED = "no tank selected";
        public static final String NO_TARGET = "no-target";
        public static final String NO_TOOL_EQUIPPED = "no tool equipped";
        public static final String NO_TRAIN_PRESENT = "there is no train present";
        public static final String NO_UNLEASHED_ENTITY = "no unleashed entity";
        public static final String OUT_OF_RANGE = "out of range";
        public static final String PERMISSION_DENIED = "permission denied";
        public static final String PLAYER_NOT_ONLINE = "player is not online";
        public static final String QUEUE_FULL = "queue is full";
        public static final String READONLY_DRIVE = "drive is read only";
        public static final String READONLY_STORAGE = "storage is readonly";
        public static final String SCAN_CANCELED = "scan was canceled";
        public static final String SELECTED_SLOT_EMPTY = "selected slot is empty";
        public static final String SLOT_INDEX_OUT_OF_BOUNDS = "slot index out of bounds";
        public static final String STATION_NOT_ON_TRACK = "station is not connected to a track";
        public static final String TABLE_CLOTH_NOT_EMPTY = "table cloth isn't empty";
        public static final String TCP_UNAVAILABLE = "tcp connections are unavailable";
        public static final String TOO_MANY_LEASHED_ENTITIES = "too many leashed entities";
        public static final String TOO_MANY_OPEN_CONNECTIONS = "too many open connections";
        public static final String TOO_MANY_OPEN_HANDLES = "too many open handles";
        public static final String TOO_MANY_OPEN_PORTS = "too many open ports";
        public static final String TURBINE_NOT_FORMED = "turbine is not formed";
        public static final String UNKNOWN_COLOR = "unknown color: %s";
        public static final String UNKNOWN_CONFIGURATION = "unknown configuration: \"%s\", possible configurations are %s";
        public static final String UNKNOWN_OPERATOR = "unknown operator: %s";
        public static final String UNSUPPORTED_DEPTH = "unsupported depth";
        public static final String UNSUPPORTED_MODE = "unsupported mode";
        public static final String UNSUPPORTED_RESOLUTION = "unsupported resolution";
        public static final String UNSUPPORTED_VIEWPORT_SIZE = "unsupported viewport size";
        public static final String VOLUME_TOO_LARGE = "volume too large (maximum is 64)";
    }

    public static ResourceLocation resource(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    public static ResourceLocation resource(String modId, String path) {
        return ResourceLocation.fromNamespaceAndPath(modId, path);
    }

    public static ResourceLocation parseResource(String resourceLocation) {
        return ResourceLocation.parse(resourceLocation);
    }
}
