package com.malidev.infiniteportals.core;

import java.util.HashMap;
import java.util.Map;

/**
 * The 43 dimensions with a hand-made generator. Any text that hashes to one of these numbers leads there; the
 * known texts are noted where they were found by trying words. Order and numbers follow the snapshot's table.
 */
public enum Special {
    G01(741472677, Zoomer.NEAREST),
    G02(236157810, Zoomer.NEAREST),
    G03(1896587401, Zoomer.NEAREST), // fleet
    G04(726931095, Zoomer.NEAREST), // ant
    G05(233542201, Zoomer.NEAREST), // sponge
    G06(669175628, Zoomer.NEAREST), // shapes
    G07(1929426645, Zoomer.NEAREST), // credits
    G08(378547252, Zoomer.COLUMN), // colors
    G09(94341406, Zoomer.COLUMN), // chess
    G10(1174283440, Zoomer.COLUMN),
    G11(1210674279, Zoomer.COLUMN), // darkness
    G12(344885676, Zoomer.NEAREST),
    G13(31674686, Zoomer.NEAREST), // llama; the only one whose portals are searched in generated chunks
    G14_RED(2114493792, Zoomer.COLUMN), // red
    G14_GREEN(1143264807, Zoomer.COLUMN), // green
    G14_BLUE(1049823113, Zoomer.COLUMN), // blue
    G15(1011847535, Zoomer.NEAREST), // missing
    G16(1902968744, Zoomer.NEAREST), // library
    G17(264458659, Zoomer.COLUMN),
    G18(1201319931, Zoomer.NEAREST), // content
    G19(1113696725, Zoomer.NEAREST),
    G20(1384344230, Zoomer.NEAREST), // retro
    G21(214387762, Zoomer.NEAREST),
    G22(1098962767, Zoomer.NEAREST),
    G23(927632079, Zoomer.COLUMN), // skygrid
    G24(307219718, Zoomer.NEAREST),
    G25(545072168, Zoomer.COLUMN),
    G26(1834117187, Zoomer.NEAREST),
    G27(661885389, Zoomer.NEAREST),
    G28(1036032341, Zoomer.NEAREST), // nothing
    G29(484336196, Zoomer.NEAREST),
    G30(1059552697, Zoomer.NEAREST), // slime
    G31(907661935, Zoomer.NEAREST), // spiral
    G32(1141490659, Zoomer.NEAREST), // tunnels
    G33(1028465021, Zoomer.COLUMN), // busy
    G34(2003598857, Zoomer.NEAREST),
    G35(985130845, Zoomer.COLUMN),
    G36(107712651, Zoomer.NEAREST),
    G37(251137100, Zoomer.COLUMN),
    G38(1537997313, Zoomer.COLUMN), // decay
    G39(1916276638, Zoomer.COLUMN),
    G40(894945615, Zoomer.COLUMN), // holes
    LAST_PAGE(1791460938, Zoomer.NEAREST);

    /** How the game blends the biome grid into single blocks, in the snapshot's table order. */
    public enum Zoomer { FUZZY, COLUMN, NEAREST }

    private static final Map<Integer, Special> BY_ID = new HashMap<Integer, Special>();

    static {
        for (Special special : values()) BY_ID.put(special.id, special);
    }

    public final int id;
    public final Zoomer zoomer;

    Special(int id, Zoomer zoomer) {
        this.id = id;
        this.zoomer = zoomer;
    }

    /** The special dimension with this number, or null for a generated one. */
    public static Special byId(int id) { return BY_ID.get(id); }
}
