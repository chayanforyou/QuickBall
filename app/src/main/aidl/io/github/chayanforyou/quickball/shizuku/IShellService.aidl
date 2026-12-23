package io.github.chayanforyou.quickball.shizuku;

interface IShellService {
    // Returns the output, or null if the command failed
    String run(String command) = 1;

    // Shizuku calls this number when it stops the service
    void destroy() = 16777114;
}
