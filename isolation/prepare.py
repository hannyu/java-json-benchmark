from pathlib import Path
import re
root = Path("src/main/java")
dest = Path("isolation/src/main/java")
base = Path("com/github/fabienrenaud/jjb")
for name in ["RandomUtils.java", "data/gen/DataGenerator.java", "data/gen/UsersGenerator.java", "model/Users.java", "isolation/Jackson3IsolationBenchmark.java", "isolation/InternalUsersGenerator.java"]:
    source = (root / base / name).read_text()
    if name == "model/Users.java":
        source = "\n".join(line for line in source.splitlines() if not (
            (line.startswith("import ") and not line.startswith("import java.")) or
            (line.lstrip().startswith("@") and line.strip() != "@Override")
        )) + "\n"
    target = dest / base / name
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(source)
