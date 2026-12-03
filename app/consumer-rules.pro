# Type-safe navigation resolves enum route arguments with Class.forName(serialName)
# and reads their constants through values().
-keepnames enum dev.patrickgold.florisboard.app.**
-keepclassmembers enum dev.patrickgold.florisboard.app.** {
    public static **[] values();
}
