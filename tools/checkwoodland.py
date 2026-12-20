"""Run the actual canopy generator and stand field without a Minecraft installation (JDK 21+)."""
import os
from pathlib import Path
import re
import subprocess
import tempfile

root = Path(__file__).resolve().parents[1] / "common/src/main"
package = "raccoonman.reterraforged.world.worldgen.feature.template"
directory = root / "java" / package.replace(".", "/")
palette = root / "resources/reterraforged/enhanced_trees/palettes.tsv"
with tempfile.TemporaryDirectory() as tmp:
    path = Path(tmp)
    # Keep only the production enum constants, excluding Minecraft's placement classes.
    enum = re.search(r"enum Family\s*\{[^;]+;", (directory / "TreeGeometry.java").read_text())[0]
    stub = path / "TreeGeometry.java"
    stub.write_text("package " + package + "; class TreeGeometry {" + enum + "}}")
    subprocess.run(["java", "-m", "jdk.compiler/com.sun.tools.javac.Main", "-d", tmp,
                    str(stub), str(directory / "ForestGenome.java"), str(directory / "ForestDensity.java"), str(directory / "TreeForms.java"),
                    str(Path(__file__).with_name("WoodlandCheck.java"))], check=True)
    subprocess.run(["java", "-ea", "-Xmx512m", "-cp", tmp + os.pathsep + str(root / "resources"), package + ".WoodlandCheck", str(palette)], check=True)
