package io.github.mgjuhler.villagertradeinfo.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class GuideMathTest {
	// Minecraft yaw: 0 looks south (+z), 90 west (-x), 180 north (-z), -90 east (+x).
	private static final int AHEAD = 0;
	private static final int RIGHT = 2;
	private static final int BEHIND = 4;
	private static final int LEFT = 6;

	@Test
	void distanceIsHorizontal() {
		assertEquals(5.0, GuideMath.distance(0, 0, 3, 4), 1e-9);
		assertEquals(0.0, GuideMath.distance(7, -2, 7, -2), 1e-9);
	}

	@Test
	void targetStraightAheadForEveryFacing() {
		assertEquals(AHEAD, GuideMath.arrow(0, 0, 0f, 0, 10), "south");
		assertEquals(AHEAD, GuideMath.arrow(0, 0, 90f, -10, 0), "west");
		assertEquals(AHEAD, GuideMath.arrow(0, 0, 180f, 0, -10), "north");
		assertEquals(AHEAD, GuideMath.arrow(0, 0, -90f, 10, 0), "east");
	}

	@Test
	void rightLeftAndBehindWhenLookingSouth() {
		assertEquals(RIGHT, GuideMath.arrow(0, 0, 0f, -10, 0), "west is to the right of someone looking south");
		assertEquals(LEFT, GuideMath.arrow(0, 0, 0f, 10, 0));
		assertEquals(BEHIND, GuideMath.arrow(0, 0, 0f, 0, -10));
	}

	@Test
	void diagonals() {
		assertEquals(1, GuideMath.arrow(0, 0, 0f, -10, 10), "ahead and to the right");
		assertEquals(7, GuideMath.arrow(0, 0, 0f, 10, 10), "ahead and to the left");
		assertEquals(3, GuideMath.arrow(0, 0, 0f, -10, -10));
		assertEquals(5, GuideMath.arrow(0, 0, 0f, 10, -10));
	}

	@Test
	void yawOutsideOneTurnIsHandled() {
		assertEquals(AHEAD, GuideMath.arrow(0, 0, 450f, -10, 0), "450 is 90");
		assertEquals(AHEAD, GuideMath.arrow(0, 0, -270f, -10, 0), "-270 is 90");
		assertEquals(BEHIND, GuideMath.arrow(0, 0, 1260f, 0, 10), "1260 is 180");
	}

	@Test
	void playerPositionIsUsed() {
		assertEquals(AHEAD, GuideMath.arrow(100, 100, 0f, 100, 150));
		assertEquals(BEHIND, GuideMath.arrow(100, 100, 0f, 100, 50));
	}

	@Test
	void standingOnTheTargetPointsAhead() {
		assertEquals(AHEAD, GuideMath.arrow(5, 5, 37f, 5, 5));
	}

	@Test
	void verticalNeedsMoreThanTwoBlocks() {
		assertEquals(0, GuideMath.vertical(64, 66));
		assertEquals(1, GuideMath.vertical(64, 66.5));
		assertEquals(0, GuideMath.vertical(64, 62));
		assertEquals(-1, GuideMath.vertical(64, 61.5));
	}
}
