package org.entos.fairlight.game;

import org.entos.fairlight.core.def.Rules;
import org.entos.fairlight.core.model.World;
import org.entos.fairlight.core.sim.InputFrame;
import org.entos.fairlight.core.sim.Simulation;
import org.entos.fairlight.core.sim.StepResult;
import org.entos.fairlight.scene.CameraDirector;
import org.entos.fairlight.scene.Scene;
import org.entos.fairlight.scene.SceneBuilder;

/** Ett pågående spel: världen, reglerna och kameran. Går att köra utan fönster. */
public final class Session {
    public final World world;
    public final Simulation sim;
    public final CameraDirector director = new CameraDirector();

    public Session(World world, Rules rules) {
        this.world = world;
        this.sim = new Simulation(world, rules);
        director.snap(world);
    }

    public Session(World world) { this(world, new Rules()); }

    public StepResult step(InputFrame in) {
        StepResult r = sim.step(in);
        director.step(world, Rules.DT);
        return r;
    }

    public Scene scene() {
        return SceneBuilder.build(world, world.player().spaceId, false);
    }
}
