package dev.elistrr.optimizer.tweak.v1_7_10;

import dev.elistrr.optimizer.OptimizerDebug;
import net.minecraft.launchwrapper.ITweaker;
import net.minecraft.launchwrapper.Launch;
import net.minecraft.launchwrapper.LaunchClassLoader;
import org.spongepowered.asm.launch.MixinBootstrap;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.Mixins;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class OptimizerTweaker implements ITweaker {
    private final List<String> launchArgs = new ArrayList<String>();

    @Override
    public void acceptOptions(List<String> args, File gameDir, File assetsDir, String profile) {
        if (args != null) {
            launchArgs.addAll(args);
        }
        addArgIfMissing("--version", profile);
        if (gameDir != null) {
            addArgIfMissing("--gameDir", gameDir.getAbsolutePath());
        }
        if (assetsDir != null) {
            addArgIfMissing("--assetsDir", assetsDir.getAbsolutePath());
        }
    }

    @Override
    public void injectIntoClassLoader(LaunchClassLoader classLoader) {
        OptimizerDebug.log("1.7.10 OptimizerTweaker injectIntoClassLoader");
        MixinBootstrap.init();
        Mixins.addConfiguration("mixins.com.optimizer.1_7_10.json");
        MixinEnvironment.getDefaultEnvironment().setSide(MixinEnvironment.Side.CLIENT);
    }

    @Override
    public String getLaunchTarget() {
        return "net.minecraft.client.main.Main";
    }

    @Override
    public String[] getLaunchArguments() {
        Object argList = Launch.blackboard.get("ArgumentList");
        if (argList instanceof List<?> && !((List<?>) argList).isEmpty()) {
            OptimizerDebug.log("1.7.10 OptimizerTweaker skipping duplicate launch args count=" + ((List<?>) argList).size());
            return new String[0];
        }
        OptimizerDebug.log("1.7.10 OptimizerTweaker supplying launch args count=" + launchArgs.size());
        return launchArgs.toArray(new String[0]);
    }

    private void addArgIfMissing(String key, String value) {
        if (value == null || launchArgs.contains(key)) {
            return;
        }
        launchArgs.add(key);
        launchArgs.add(value);
    }
}