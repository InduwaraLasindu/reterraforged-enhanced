package raccoonman.reterraforged.world.worldgen.wildlands;

import static raccoonman.reterraforged.world.worldgen.wildlands.Field.*;

/** Revision 4. Only continuous world fields enter these functions. No chunk RNG. */
public final class Mosaic {
    private Mosaic() {}

    // Positive values mark shaded hollows and lee slopes. Negative values
    // mark wind-scoured convex spurs. All inputs are bounded world fields.
    static double shelter(double shade, double hollow, double wind, double wet, double gully) {
        return Math.clamp(0.28*shade + 0.47*hollow - 0.32*wind + 0.32*(wet-0.5)
            + 0.24*gully,-1,1);
    }

    static double snowShift(double relief, double shelter, double patch, double grains) {
        double reach = Math.clamp(relief*0.105, 6, 34);
        return reach * (0.24*patch + 0.18*grains - shelter);
    }

    // Forest influence is the normalized sum of compatible climate samples.
    // Suppress litter on washed-out or exposed ground.
    static double litter(double canopy, double wet, double slope, double altitude) {
        return ramp(0.08,0.82,canopy) * ramp(0.18,0.72,wet)
            * ramp(0.72,0.19,slope) * ramp(1.02,0.72,altitude);
    }

    public static double fringe(double interior, double moisture, double slope, double patch) {
        double shelter = ramp(0.58,0.12,slope) * ramp(0.18,0.72,moisture);
        double edge = ramp(-0.16,0.76,interior+0.22*patch);
        return mix(0.52+0.22*shelter,1,edge);
    }

    // Reserve a sheltered, vegetated ribbon above the immediate waterline.
    // A positive lee means the prevailing westerly wind passed over higher ground.
    public static double moisture(Hillslope.Soil s, double regional, double riverMask, double shadow) {
        double flood = ramp(0.78,0.22,riverMask) * ramp(0.48,0.08,s.slope());
        double recharge = ramp(0.65,2.7,s.flow()) * ramp(0.9,0.12,s.slope());
        double drain = ramp(0.19,0.94,s.slope()) * (0.45 + 0.55*s.hard());
        return Math.clamp(regional + 0.19*flood + 0.15*recharge - 0.17*drain
            - 0.24*shadow*s.lee() + 0.08*ramp(0,1.6,s.deposit()),0,1);
    }

    // Widen high, wet valley floors and retain the shoulders. Softer, drier
    // sedimentary beds instead form shelves, continuous through the risers.
    public static double land(double h, double room, double arid, double vent,
                              Hillslope.Soil s, double strength) {
        if (h <= 10 || h >= room-24 || vent >= 1 || strength <= 0) return h;
        double window = ramp(10,38,h)*ramp(room-24,room-60,h)*(1-vent)*strength;
        double high = ramp(0.32,0.66,h/room);
        double valley = ramp(0.69,2.5,s.flow()) * ramp(1.06,0.21,s.slope());
        double ice = high*(1-arid)*valley*(1-0.55*s.hard());
        double scale = Math.clamp(room/512,0.75,2.8);
        double spacing = scale*(7+4*s.hard());
        double phase = h/spacing;
        double part = phase-Math.floor(phase);
        double shelf = (ramp(0.22,0.78,part)-part)*spacing;
        double wall = ramp(0.09,0.38,s.slope())*ramp(1.34,0.72,s.slope());
        double apron = ramp(0.08,1.45,s.deposit())*ramp(0.7,0.22,s.slope());
        double delta = arid*wall*shelf + scale*(1.4*apron - 4.5*ice);
        return h + window*Math.clamp(delta,-0.18*h,0.18*(room-h));
    }

    // A 4x4 separable filter over the 8-block climate lattice. At either end
    // of the interval the disappearing sample has zero weight.
    static double weight(int offset, double t) {
        return Math.max(0, 2-Math.abs(offset-t))*0.25;
    }

    static double contact(double exposure, double slope, double hollow, double patch, double grain) {
        double transition = ramp(0.26,0.56,exposure)*ramp(1.22,0.76,exposure);
        double outcrop = 0.19*patch + 0.16*grain - 0.12*hollow;
        return exposure + transition*outcrop*ramp(1.5,0.85,slope);
    }
}
