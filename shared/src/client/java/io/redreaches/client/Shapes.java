package io.redreaches.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** What the creatures are made of. tools/make_textures.py reads the boxes from this file, so that the paint always fits. */
final class Shapes {
	private Shapes() {
	}

	/** A box: where its paint starts on the texture, one of its corners, and its size. */
	private record Box(int u, int v, float x, float y, float z, float wide, float high, float deep, boolean mirrored) {
	}

	private static Box box(int u, int v, double x, double y, double z, double wide, double high, double deep) {
		return new Box(u, v, (float) x, (float) y, (float) z, (float) wide, (float) high, (float) deep, false);
	}

	private static Box mirror(int u, int v, double x, double y, double z, double wide, double high, double deep) {
		return new Box(u, v, (float) x, (float) y, (float) z, (float) wide, (float) high, (float) deep, true);
	}

	private static PartDefinition part(PartDefinition on, String name, double x, double y, double z, Box... boxes) {
		CubeListBuilder cubes = CubeListBuilder.create();
		for (Box box : boxes) {
			cubes.texOffs(box.u, box.v).mirror(box.mirrored).addBox(box.x, box.y, box.z, box.wide, box.high, box.deep);
		}
		return on.addOrReplaceChild(name, cubes, PartPose.offset((float) x, (float) y, (float) z));
	}

	static LayerDefinition vulture() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition body = part(mesh.getRoot(), "body", 0, 16, 0, box(0, 0, -3, -3, -5, 6, 6, 10));
		part(body, "ruff", 0, -1, -5, box(32, 0, -2.5, -2.5, -2, 5, 5, 2));
		part(body, "head", 0, -2, -7, box(46, 0, -1.5, -2.5, -3, 3, 3, 4), box(32, 8, -0.5, -1.5, -5, 1, 2, 2));
		part(body, "tail", 0, -2, 5, box(0, 16, -3, 0, 0, 6, 1, 6));
		PartDefinition right = part(body, "right_wing", -3, -2, -2, box(0, 24, -9, 0, -2, 9, 1, 8));
		part(right, "right_tip", -9, 0, 0, box(0, 34, -10, 0, -2, 10, 1, 7));
		PartDefinition left = part(body, "left_wing", 3, -2, -2, mirror(0, 24, 0, 0, -2, 9, 1, 8));
		part(left, "left_tip", 9, 0, 0, mirror(0, 34, 0, 0, -2, 10, 1, 7));
		part(body, "right_leg", -1.5, 3, 1, box(48, 8, -1, 0, -1, 2, 5, 2));
		part(body, "left_leg", 1.5, 3, 1, mirror(48, 8, -1, 0, -1, 2, 5, 2));
		return LayerDefinition.create(mesh, 64, 64);
	}

	static LayerDefinition rattlesnake() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		part(root, "head", 0, 22.5, -9, box(16, 0, -2, -1.5, -3, 4, 3, 4), box(34, 0, -0.5, 0, -5, 1, 0, 2));
		part(root, "body1", 0, 22.5, -6, box(0, 0, -1.5, -1, -2, 3, 2, 4));
		part(root, "body2", 0, 22.5, -3, box(0, 8, -1.5, -1, -2, 3, 2, 4));
		part(root, "body3", 0, 22.5, 0, box(0, 0, -1.5, -1, -2, 3, 2, 4));
		part(root, "body4", 0, 22.5, 3, box(0, 8, -1.5, -1, -2, 3, 2, 4));
		part(root, "body5", 0, 22.5, 6, box(0, 0, -1.5, -1, -2, 3, 2, 4));
		part(root, "body6", 0, 22.5, 9, box(0, 8, -1.5, -1, -2, 3, 2, 4));
		part(root, "rattle", 0, 22.5, 12, box(16, 8, -1, -1, -2, 2, 2, 4));
		return LayerDefinition.create(mesh, 64, 32);
	}

	static LayerDefinition drifter() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition head = part(root, "head", 0, 0, 0, box(0, 0, -4, -8, -4, 8, 8, 8));
		part(head, "hat", 0, 0, 0, box(0, 32, -7, -7.5, -7, 14, 1, 14), box(32, 0, -4, -11.5, -4, 8, 4, 8));
		part(head, "bandana", 0, 0, 0, box(0, 48, -4.5, -3.5, -4.5, 9, 4, 9));
		PartDefinition body = part(root, "body", 0, 0, 0, box(16, 16, -4, 0, -2, 8, 12, 4));
		part(body, "poncho", 0, 0, 0, box(64, 0, -5.5, -0.5, -3.5, 11, 9, 7));
		PartDefinition right = part(root, "right_arm", -5, 2, 0, box(40, 16, -3, -2, -2, 4, 12, 4));
		part(right, "iron", -1, 9, 0, box(64, 18, -0.5, 1, -2, 1, 7, 2), box(72, 18, -0.5, -1, -1, 1, 2, 4));
		part(root, "left_arm", 5, 2, 0, mirror(40, 16, -1, -2, -2, 4, 12, 4));
		part(root, "right_leg", -2, 12, 0, box(0, 16, -2, 0, -2, 4, 12, 4));
		part(root, "left_leg", 2, 12, 0, mirror(0, 16, -2, 0, -2, 4, 12, 4));
		return LayerDefinition.create(mesh, 128, 64);
	}

	static LayerDefinition sunWarden() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = part(root, "body", 0, 10, 0, box(0, 24, -12, -20, -7, 24, 20, 14), box(72, 0, -5, -16, -8.2, 10, 10, 1), box(36, 80, -12.5, -5, -7.5, 25, 4, 15));
		part(body, "head", 0, -20, -4, box(76, 24, -5, -9, -5, 10, 10, 10), box(36, 0, -9, -16, 0, 18, 14, 0));
		part(body, "right_arm", -12, -16, 0, box(0, 60, -8, -3, -5, 8, 26, 9), box(36, 60, -9, -5, -6, 10, 6, 11));
		part(body, "left_arm", 12, -16, 0, mirror(0, 60, 0, -3, -5, 8, 26, 9), mirror(36, 60, -1, -5, -6, 10, 6, 11));
		part(root, "right_leg", -6, 10, 0, box(0, 0, -4, 0, -4.5, 8, 14, 9));
		part(root, "left_leg", 6, 10, 0, mirror(0, 0, -4, 0, -4.5, 8, 14, 9));
		return LayerDefinition.create(mesh, 128, 128);
	}

	static LayerDefinition tumbleweed() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition ball = part(mesh.getRoot(), "ball", 0, 17.5, 0, box(0, 0, -5, -5, -5, 10, 10, 10));
		part(ball, "across", 0, 0, 0, box(0, 20, -6.5, -6.5, 0, 13, 13, 0));
		part(ball, "along", 0, 0, 0, box(0, 20, -6.5, -6.5, 0, 13, 13, 0));
		part(ball, "flat", 0, 0, 0, box(0, 20, -6.5, -6.5, 0, 13, 13, 0));
		return LayerDefinition.create(mesh, 64, 64);
	}

	static LayerDefinition dustDevil() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		part(root, "ring0", 0, 24, 0, box(0, 0, -4, -10, -4, 8, 10, 8));
		part(root, "ring1", 0, 14, 0, box(0, 18, -6, -10, -6, 12, 10, 12));
		part(root, "ring2", 0, 4, 0, box(0, 40, -8, -10, -8, 16, 10, 16));
		part(root, "ring3", 0, -6, 0, box(0, 66, -11, -10, -11, 22, 10, 22));
		part(root, "ring4", 0, -16, 0, box(0, 98, -14, -10, -14, 28, 10, 28));
		part(root, "ring5", 0, -26, 0, box(0, 136, -16, -10, -16, 32, 10, 32));
		return LayerDefinition.create(mesh, 128, 192);
	}
}
