package raccoonman.reterraforged.world.worldgen.feature.template;

import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TrailScenesTest {
    @Test void everySceneIsSupportedAndRotatesWithoutOverlap() {
        for (var form:TrailScenes.Form.values())for(int r=0;r<4;r++) {
            Set<Integer> occupied=new HashSet<>();
            for(var c:form.columns) {
                int x=c.x(),z=c.z();
                for(int j=0;j<r;j++){int tmp=x;x=-z;z=tmp;}
                assertTrue(Math.abs(x)<=2 && Math.abs(z)<=2);
                assertTrue(occupied.add(x+z*7));
                assertTrue(c.stack().matches("[wrv]+[sm]?|s"));
            }
            assertTrue(occupied.contains(0));
        }
    }
}
