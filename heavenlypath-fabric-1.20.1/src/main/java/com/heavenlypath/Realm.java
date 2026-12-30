package com.heavenlypath;

public final class Realm {
    public static final String[] NAMES = {
        "Body Tempering", "Qi Gathering", "Qi Condensation", "Foundation Establishment",
        "Core Formation", "Nascent Soul", "Soul Transformation", "Void Refinement",
        "Mahayana", "Tribulation Transcendence", "Immortal Realm"
    };
    public static final String[] STAGES = {"Early", "Middle", "Late", "Peak"};
    public static final int MAX = NAMES.length - 1;

    public static int requiredQi(int realm, int stage) {
        return (int) (100 * Math.pow(1.7, realm) * (1 + stage * 0.35));
    }
    private Realm() {}
}
