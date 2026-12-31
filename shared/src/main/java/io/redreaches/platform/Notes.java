package io.redreaches.platform;

/** What a creature writes down when the world is saved, and reads when it is opened again. */
public interface Notes {
	void put(String key, int value);

	void put(String key, boolean value);

	int get(String key, int otherwise);

	boolean get(String key, boolean otherwise);
}
