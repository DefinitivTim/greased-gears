package com.seibel.distanthorizons.api.methods.events.abstractEvents;
public abstract class DhApiBeforeBufferRenderEvent {
    public static class EventParam extends com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiRenderParam {
        public com.seibel.distanthorizons.api.objects.math.DhApiVec3f modelPos;
        public void update(com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiRenderParam source, com.seibel.distanthorizons.api.objects.math.DhApiVec3f pos) {}
    }
}
