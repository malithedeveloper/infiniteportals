package com.malidev.infiniteportals.core;

import java.io.InputStream;

/** Names shared by every build of the mod. */
public final class Core {
    public static final String MOD_ID = "infiniteportals";

    private Core() {}

    /**
     * A file of the snapshot jar at its path there, or null. The files are Mojang's, so the repository does not hold
     * them: a platform's build copies them under infiniteportals/snapshot/, where no other mod's files can shadow them.
     */
    public static InputStream snapshotFile(String path) {
        return Core.class.getResourceAsStream("/" + MOD_ID + "/snapshot/" + path);
    }
}
