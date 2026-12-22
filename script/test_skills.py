import re
import unittest
from pathlib import Path

try:
    import yaml
except ImportError:
    yaml = None

REPO = Path(__file__).resolve().parent.parent
SKILLS = REPO / ".agents/skills"
CLAUDE_SKILLS = REPO / ".claude/skills"
LINK = re.compile(r"\]\(([^)\s]+)\)")
HEADING = re.compile(r"^#+\s+(.*)$", re.M)
FENCE = re.compile(r"^```.*?^```", re.M | re.S)


def anchors(document: Path) -> set[str]:
    """The anchors GitHub gives to the headings of a document."""
    headings = HEADING.findall(FENCE.sub("", document.read_text()))
    return {re.sub(r"[^\w\- ]", "", heading.lower()).strip().replace(" ", "-") for heading in headings}


@unittest.skipIf(yaml is None, "needs PyYAML")
class SkillsTest(unittest.TestCase):
    """The skills load in Claude Code and Codex from one copy, and their links work."""

    skills = sorted(path.parent for path in SKILLS.glob("*/SKILL.md"))

    def test_the_frontmatter_has_only_the_fields_that_both_tools_read(self):
        self.assertTrue(self.skills)
        for skill in self.skills:
            with self.subTest(skill=skill.name):
                _, header, body = (skill / "SKILL.md").read_text().split("---\n", 2)
                fields = yaml.safe_load(header)
                self.assertEqual({"name", "description"}, set(fields))
                self.assertEqual(skill.name, fields["name"])
                self.assertLessEqual(len(fields["description"]), 1024)
                self.assertTrue(body.strip())

    def test_claude_code_sees_the_same_skills(self):
        self.assertEqual([s.name for s in self.skills], sorted(p.name for p in CLAUDE_SKILLS.iterdir()))
        for skill in self.skills:
            link = CLAUDE_SKILLS / skill.name
            self.assertTrue(link.is_symlink(), link)
            self.assertFalse(link.readlink().is_absolute(), link)
            self.assertEqual(skill.resolve(), link.resolve())

    def test_relative_links_and_their_anchors_exist(self):
        for document in sorted(SKILLS.glob("**/*.md")):
            for target in LINK.findall(document.read_text()):
                if "://" in target:
                    continue
                with self.subTest(document=str(document.relative_to(REPO)), target=target):
                    path, _, anchor = target.partition("#")
                    linked = (document.parent / path).resolve() if path else document
                    self.assertTrue(linked.exists())
                    if anchor:
                        self.assertIn(anchor, anchors(linked))


if __name__ == "__main__":
    unittest.main()
