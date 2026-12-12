package org.spongepowered.asm.mixin.extensibility;
// Same seven methods as in Mixin 0.8 / 0.15 (checked against SodiumMixinPlugin in Sodium 0.8.13).
public interface IMixinConfigPlugin {
    void onLoad(String mixinPackage);
    String getRefMapperConfig();
    boolean shouldApplyMixin(String targetClassName, String mixinClassName);
    void acceptTargets(java.util.Set<String> myTargets, java.util.Set<String> otherTargets);
    java.util.List<String> getMixins();
    void preApply(String targetClassName, org.objectweb.asm.tree.ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo);
    void postApply(String targetClassName, org.objectweb.asm.tree.ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo);
}
