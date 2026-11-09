package fr.arthagame.rottweilercompanions.client;

import fr.arthagame.rottweilercompanions.entity.RottweilerEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class RottweilerRenderer extends GeoEntityRenderer<RottweilerEntity> {
    public RottweilerRenderer(EntityRendererProvider.Context context) {
        super(context, new RottweilerModel());
        this.shadowRadius = 0.55F;
        this.addRenderLayer(new DogArmorLayer(this));
        this.addRenderLayer(new RedEyesLayer(this));
    }
}
