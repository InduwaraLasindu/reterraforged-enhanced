"""Extend only the camera schedule in the disposable 26.4 playtest checkout."""
from pathlib import Path

p = Path("common/src/main/java/raccoonman/reterraforged/client/RTFClientTest.java")
text = p.read_text()
start = 'for (String id : BIOMES.split(",")) {'
wait = 'next(Integer.getInteger("rtf.showcase.wait", 500));'
assert text.count(start) == text.count(wait) == 1, "Inspect new client source first"
# A second shot from the identical camera after 1,800 ticks. Then load the
# foreground behind the ridge at two points, and return to the original camera.
text = text.replace(start, """if (Boolean.getBoolean("rtf.revisit")) {
			int index = 1;
			list.add(index, mountains);
			named.add(index++, "mountains-wait");
			for (int offset : new int[]{352, 704}) {
				float[] ahead = mountains.clone();
				ahead[2] -= offset;
				list.add(index, ahead);
				named.add(index++, "north-" + offset);
			}
			list.add(index, mountains);
			named.add(index++, "mountains-return");
			// Walk a continuous line of overlapping 16-chunk views to the spawn area.
			for (int offset = 256; offset <= 1536; offset += 256) {
				float[] ahead = mountains.clone();
				ahead[2] -= offset;
				list.add(index, ahead);
				named.add(index++, "travel-" + offset);
			}
			list.add(index, mountains);
			named.add(index, "mountains-travel");
		}
		""" + start)
text = text.replace(wait, """RTFCommon.LOGGER.info("[RTF revisit] {} camera {}", names[i / 2], java.util.Arrays.toString(spot));
						next(names[i / 2].equals("mountains-wait") ? 1800 : Integer.getInteger("rtf.showcase.wait", 500));""")
p.write_text(text)

# Stop after the ridge comparison. The original revisit covers the other biomes.
tool = Path("tools/epic-playtest.sh")
lines = tool.read_text()
a = lines.index("    for shot in preset-screen")
b = lines.index('    if [[ "$PROFILE" == voxy* ]]; then', a)
tool.write_text(lines[:a]+'''    for shot in preset-screen mountains mountains-wait north-352 north-704 mountains-return travel-{256,512,768,1024,1280,1536} mountains-travel; do
        test -s "run/clienttest-fabric/rtf-$shot.png" || exit 1
    done
''' + lines[b:])
s = p.read_text()
a = 'int i = step - 6;'
assert s.count(a) == 1
p.write_text(s.replace(a, a+'\n\t\t\t\tif (i >= 24) i = spots.length * 2;'))
