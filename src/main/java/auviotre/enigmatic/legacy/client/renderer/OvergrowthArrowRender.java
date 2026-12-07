package auviotre.enigmatic.legacy.client.renderer;

import auviotre.enigmatic.legacy.EnigmaticLegacy;
import auviotre.enigmatic.legacy.contents.entity.projectile.OvergrowthArrow;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ArrowRenderState;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class OvergrowthArrowRender extends ArrowRenderer<OvergrowthArrow, OvergrowthArrowRender.State> {
    public static final Identifier BLOOM = EnigmaticLegacy.location("textures/entity/projectiles/overgrowth_bloom_arrow.png");
    public static final Identifier VINE = EnigmaticLegacy.location("textures/entity/projectiles/overgrowth_vine_arrow.png");

    public OvergrowthArrowRender(EntityRendererProvider.Context context) {
        super(context);
    }

    protected Identifier getTextureLocation(State state) {
        return state.vine ? VINE : BLOOM;
    }

    public State createRenderState() {
        return new State();
    }

    public void extractRenderState(OvergrowthArrow arrow, State state, float partialTicks) {
        super.extractRenderState(arrow, state, partialTicks);
        state.vine = arrow.isVineMode();
    }

    @OnlyIn(Dist.CLIENT)
    public static class State extends ArrowRenderState {
        public boolean vine;
    }
}
