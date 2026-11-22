package me.pepperbell.continuity.api.client;
public interface ContinuityFeatureStates {
    static ContinuityFeatureStates get() { return null; }
    FeatureState getConnectedTexturesState();
    FeatureState getEmissiveTexturesState();
    interface FeatureState { boolean isEnabled(); void enable(); void disable(); }
}
