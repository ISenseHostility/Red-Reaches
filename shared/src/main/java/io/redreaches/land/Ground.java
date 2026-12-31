package io.redreaches.land;

/** What can be known of a place before it exists. */
public interface Ground {
	/** The highest block there. */
	int height(int x, int z);

	/** Quick to answer, unlike the height. */
	boolean isBadlands(int x, int z);

	int sea();

	int bottom();
}
