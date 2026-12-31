package dev.wrench.util;

/** One "Targets" choice shared by KillAura and TriggerBot. */
public final class TargetFilter {
    public static final String[] OPTIONS = {"Players", "Animals", "Players + Animals", "Hostile", "Everything"};

    private TargetFilter() {}

    /** Animals means every non-hostile mob: animals, villagers, golems and so on. */
    public static boolean kindAllowed(String targets, EntityKind kind) {
        return switch (kind) {
            case PLAYER -> targets.equals("Players") || targets.equals("Players + Animals") || targets.equals("Everything");
            case PASSIVE -> targets.equals("Animals") || targets.equals("Players + Animals") || targets.equals("Everything");
            case HOSTILE -> targets.equals("Hostile") || targets.equals("Everything");
            case IGNORED -> false;
        };
    }
}
