package io.redreaches.client;

import io.redreaches.creature.Motion;
import java.util.function.Consumer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** How the creatures move. Each of these takes hold of a model once, and from then on bends it to one moment after another. */
final class Poses {
	private static final float DEGREE = Mth.DEG_TO_RAD;

	private Poses() {
	}

	private static float mix(float by, float from, float to) {
		return from + (to - from) * by;
	}

	static Consumer<Motion> vulture(ModelPart root) {
		ModelPart body = root.getChild("body");
		ModelPart head = body.getChild("head");
		ModelPart tail = body.getChild("tail");
		ModelPart rightWing = body.getChild("right_wing");
		ModelPart rightTip = rightWing.getChild("right_tip");
		ModelPart leftWing = body.getChild("left_wing");
		ModelPart leftTip = leftWing.getChild("left_tip");
		ModelPart rightLeg = body.getChild("right_leg");
		ModelPart leftLeg = body.getChild("left_leg");
		return m -> {
			if (m.on) {
				// On the ground, with its wings put away, picking at something
				body.xRot = -0.35F;
				body.zRot = 0;
				head.xRot = 0.35F + 1.1F * m.c;
				tail.xRot = -0.1F;
				rightWing.yRot = 1.3F;
				rightWing.zRot = -0.25F;
				rightTip.yRot = 0.25F;
				rightTip.zRot = 0;
				rightLeg.xRot = 0.35F;
			} else {
				float beat = Mth.sin(m.age * 0.55F);
				body.xRot = 0;
				body.zRot = m.a * DEGREE;
				head.xRot = 0.35F + 0.08F * Mth.sin(m.age * 0.05F);
				tail.xRot = 0.05F * Mth.sin(m.age * 0.11F);
				rightWing.yRot = 0;
				rightWing.zRot = 0.2F + 0.03F * Mth.sin(m.age * 0.09F) + m.b * 0.55F * beat;
				rightTip.yRot = 0.12F;
				rightTip.zRot = 0.06F + m.b * 0.45F * Mth.sin(m.age * 0.55F - 0.9F);
				rightLeg.xRot = 1.35F;
			}
			leftWing.yRot = -rightWing.yRot;
			leftWing.zRot = -rightWing.zRot;
			leftTip.yRot = -rightTip.yRot;
			leftTip.zRot = -rightTip.zRot;
			leftLeg.xRot = rightLeg.xRot;
		};
	}

	static Consumer<Motion> rattlesnake(ModelPart root) {
		String[] names = {"head", "body1", "body2", "body3", "body4", "body5", "body6", "rattle"};
		ModelPart[] parts = new ModelPart[names.length];
		for (int i = 0; i < names.length; i++) {
			parts[i] = root.getChild(names[i]);
		}
		return m -> {
			for (int i = 0; i < parts.length; i++) {
				float s = i / 7F;
				float[] here = snake(m, s);
				float[] ahead = snake(m, s - 0.05F);
				ModelPart part = parts[i];
				part.x = here[0];
				part.y = here[1];
				part.z = here[2];
				part.yRot = (float) Mth.atan2(-(ahead[0] - here[0]), -(ahead[2] - here[2]));
				part.xRot = 0;
			}
			// Coiled up, its head looks at whoever comes too close.
			parts[0].yRot = mix(m.a, parts[0].yRot, m.headYaw * DEGREE);
			parts[0].xRot = mix(m.a, 0, m.headPitch * DEGREE);
			parts[7].xRot = mix(m.a, 0, -0.9F);
			parts[7].zRot = m.a * 0.25F * Mth.sin(m.age * 3.1F);
		};
	}

	/** Where the snake is, from 0 at its head to 1 at its tail: stretched out, rolled up, or in between. */
	private static float[] snake(Motion m, float s) {
		float bends = 1.4F + 1.2F * Math.min(1, m.stride);
		float x = bends * Mth.sin(s * 9 - m.walk * 1.1F) * (0.35F + 0.65F * s);
		float z = (s - 0.45F) * 22;
		float angle = 1.6F + s * 10.5F;
		float out = 0.6F + s * 5.2F;
		float raised = Math.max(0, 0.3F - s) * 18;
		float coilX = out * Mth.cos(angle);
		float coilZ = out * Mth.sin(angle) - Math.max(0, 0.16F - s) * 14;
		float coilY = 23 - 1.6F * (1 - s) - raised - Math.max(0, s - 0.9F) * 18;
		return new float[] {mix(m.a, x, coilX), mix(m.a, 22.9F, coilY), mix(m.a, z, coilZ)};
	}

	static Consumer<Motion> drifter(ModelPart root) {
		ModelPart head = root.getChild("head");
		ModelPart body = root.getChild("body");
		ModelPart rightArm = root.getChild("right_arm");
		ModelPart leftArm = root.getChild("left_arm");
		ModelPart rightLeg = root.getChild("right_leg");
		ModelPart leftLeg = root.getChild("left_leg");
		ModelPart iron = rightArm.getChild("iron");
		return m -> {
			float step = Mth.cos(m.walk * 0.6662F) * Math.min(1, m.stride);
			// Until something happens he keeps his hat over his eyes.
			head.yRot = m.headYaw * DEGREE;
			head.xRot = m.on ? 0.42F : m.headPitch * DEGREE + 0.12F * m.b * Mth.sin(m.age * 1.5F);
			body.xRot = m.b * 0.25F;
			rightLeg.xRot = step * 1.1F;
			leftLeg.xRot = -step * 1.1F;
			leftArm.xRot = step * 0.7F;
			leftArm.zRot = -0.08F - 0.02F * Mth.cos(m.age * 0.09F) - m.b * 0.7F;
			// His hand waits next to the iron, and then it does not.
			rightArm.xRot = mix(m.a, -step * 0.7F, -1.5F + m.headPitch * DEGREE);
			rightArm.yRot = mix(m.a, 0, -0.12F + m.headYaw * DEGREE);
			rightArm.zRot = m.on ? 0.08F : mix(m.a, 0.32F, 0) + m.b * 0.8F;
			iron.visible = !m.on;
		};
	}

	static Consumer<Motion> sunWarden(ModelPart root) {
		ModelPart body = root.getChild("body");
		ModelPart head = body.getChild("head");
		ModelPart rightArm = body.getChild("right_arm");
		ModelPart leftArm = body.getChild("left_arm");
		ModelPart rightLeg = root.getChild("right_leg");
		ModelPart leftLeg = root.getChild("left_leg");
		return m -> {
			float step = m.on ? 0 : Mth.cos(m.walk * 0.45F) * Math.min(1, m.stride * 1.5F);
			float breath = m.on ? 0 : Mth.sin(m.age * 0.07F);
			body.xRot = m.on ? 0.28F : 0.05F - 0.22F * m.b + 0.12F * m.a;
			body.yRot = step * 0.1F;
			head.yRot = m.on ? 0 : m.headYaw * DEGREE * 0.7F;
			head.xRot = m.on ? 0.65F : m.headPitch * DEGREE - body.xRot;
			rightArm.xRot = m.on ? -0.28F : step * 0.6F - 2.75F * m.a - 0.05F;
			leftArm.xRot = m.on ? -0.28F : -step * 0.6F - 2.75F * m.a - 0.05F;
			rightArm.zRot = 0.06F + 0.02F * breath + 0.75F * m.b;
			leftArm.zRot = -rightArm.zRot;
			rightLeg.xRot = -step * 0.65F;
			leftLeg.xRot = step * 0.65F;
		};
	}

	static Consumer<Motion> tumbleweed(ModelPart root) {
		ModelPart ball = root.getChild("ball");
		ModelPart along = ball.getChild("along");
		ModelPart flat = ball.getChild("flat");
		return m -> {
			along.yRot = Mth.HALF_PI;
			flat.xRot = Mth.HALF_PI;
			ball.xRot = m.a;
			ball.zRot = 0.35F * Mth.sin(m.a * 0.5F);
		};
	}

	static Consumer<Motion> dustDevil(ModelPart root) {
		ModelPart[] rings = new ModelPart[6];
		for (int i = 0; i < rings.length; i++) {
			rings[i] = root.getChild("ring" + i);
		}
		return m -> {
			for (int i = 0; i < rings.length; i++) {
				ModelPart ring = rings[i];
				ring.yRot = m.age * (0.62F - i * 0.055F) + i;
				ring.x = i * 1.1F * Mth.sin(m.age * 0.16F - i * 0.55F);
				ring.z = i * 1.1F * Mth.cos(m.age * 0.13F - i * 0.55F);
				ring.y = 24 - 10 * i * m.a;
				float wide = m.a * (1 + 0.06F * Mth.sin(m.age * 0.4F + i * 1.7F));
				ring.xScale = wide;
				ring.zScale = wide;
				ring.yScale = m.a;
			}
		};
	}
}
