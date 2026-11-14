"""The Crescent explorers who come down with the Selenian Emissary (v2.6.5): the very same scouts as the Crescent travellers
met in the other dimensions - same body, same mantle, the sabre always sleeping in its scabbard (they never fight, the
Emissary's escort is untouchable). Their skins are the travellers' skins (textures/entity/crescent_traveller_<n>.png, see
make_crescent_skins.py): the UV layout is identical since the geometry is the traveller's."""
import crescent_traveller as ex

NAME = "crescent_explorer"
CLASS = "CrescentExplorer"
TEX_W = ex.TEX_W

build = ex.build

ANIMS = {k: ex.ANIMS[k] for k in ("IDLE", "WALK", "GREET", "TALK")}

SETUP_ANIM = """
        this.root().getAllParts().forEach(ModelPart::resetPose);
        this.getAnyDescendantWithName("sabre").ifPresent(p -> p.visible = false);
        this.head.yRot += netHeadYaw * DEG;
        this.head.xRot += headPitch * DEG;
        this.animateWalk(WALK, limbSwing, limbSwingAmount, 2.0F, 2.5F);
        this.animate(entity.idleState, IDLE, ageInTicks);
        this.animate(entity.greetState, GREET, ageInTicks);
        this.animate(entity.talkState, TALK, ageInTicks);
"""
