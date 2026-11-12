package dev.lunardynasty.client;

/** Client copy of the Behemoth Moon state (no client-only imports: also loaded by the packet handler). */
public final class ClientMoonState {
    private static volatile boolean active;

    private ClientMoonState() {
    }

    public static void set(boolean value) {
        active = value;
    }

    public static boolean active() {
        return active;
    }
}
