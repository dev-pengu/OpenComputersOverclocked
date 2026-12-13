package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.common.robot.Robot;

import net.minecraft.core.Direction;

public class RobotTankController extends AgentTankController {

    private final Robot robot;

    public RobotTankController(Robot robot) {
        super(robot);
        this.robot = robot;
    }

    @Override
    public Direction checkSide(Arguments args, int index) {
        return checkRobotSide(robot, args, index);
    }

    static Direction checkRobotSide(Robot robot, Arguments args, int index) {
        int side = args.checkInteger(index);
        if (side != 0 && side != 1 && side != 3) {
            throw new IllegalArgumentException(ErrorMessage.INVALID_SIDE);
        }
        return robot.toGlobal(Direction.from3DDataValue(side));
    }
}
