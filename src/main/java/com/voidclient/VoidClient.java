public void setEnabled(boolean value) {
    if (value == enabled) return;

    if (value) {
        enabled = true;

        try {
            onEnable();
        } catch (Throwable t) {
            enabled = false;

            VoidClient.LOGGER.error(
                "Module {} failed on enable",
                name,
                t
            );

            try {
                onDisable();
            } catch (Throwable cleanup) {
                t.addSuppressed(cleanup);
            }
        }
    } else {
        enabled = false;

        try {
            onDisable();
        } catch (Throwable t) {
            VoidClient.LOGGER.error(
                "Module {} failed on disable",
                name,
                t
            );
        }
    }
}
