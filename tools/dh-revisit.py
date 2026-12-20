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
			named.add(index, "mountains-return");
		}
		""" + start)
text = text.replace(wait, """RTFCommon.LOGGER.info("[RTF revisit] {} camera {}", names[i / 2], java.util.Arrays.toString(spot));
						next(names[i / 2].equals("mountains-wait") ? 1800 : Integer.getInteger("rtf.showcase.wait", 500));""")
p.write_text(text)
