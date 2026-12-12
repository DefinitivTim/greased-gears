package com.seibel.distanthorizons.api.methods.events.sharedParameterObjects;
import com.seibel.distanthorizons.api.objects.math.DhApiMat4f;
public class DhApiRenderParam {
    public com.seibel.distanthorizons.api.enums.rendering.EDhApiRenderPass renderPass;
    public float partialTicks, nearClipPlane, farClipPlane;
    public final DhApiMat4f mcProjectionMatrix = null, mcModelViewMatrix = null, mcInverseMvmProjectionMatrix = null, dhProjectionMatrix = null, dhModelViewMatrix = null, dhMvmProjMatrix = null, dhInverseMvmProjectionMatrix = null;
    public int worldYOffset;
    public com.seibel.distanthorizons.api.interfaces.world.IDhApiLevelWrapper clientLevelWrapper;
    public com.seibel.distanthorizons.api.interfaces.render.renderDef.AbstractDhApiRenderDefinition renderDefinition;
    public boolean vanillaFogEnabled;
}
