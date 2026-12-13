MVN ?= mvn
ARGS ?=
TLAPM ?= tlapm
ZIG ?= zig
COMMUNITY_MODULES_REPO ?= https://github.com/tlaplus/CommunityModules
COMMUNITY_MODULES_DIR ?= libraries/community-modules
ATLAS_OUTPUT ?= target/architecture
MKDOCS ?= mkdocs
HARDENING_REPO ?= https://github.com/tlaplus/model-checker-hardening
APALACHE_REPO ?= https://github.com/apalache-mc/apalache
MANYAN_REPO ?= https://github.com/soasme/manyan
TLA_RS_REPO ?= https://github.com/fabracht/tla-rs
WARPSPEC_REPO ?= https://github.com/praveenperera/warpspec
# The WarpSpec revision that warpspec-build builds (ADR 0033): a commit or a tag. v0.4.0.
WARPSPEC_REV ?= 67b6b00dcc2d50fd059a29d8ca277471787706e9
EVERYSTATE_REPO ?= https://github.com/mattzcarey/everystate
TLX_REPO ?= https://github.com/tlaplus-x/tlx
TTLA_REPO ?= https://github.com/voiys/tiger-tla
IRONTLA_REPO ?= https://github.com/miolini/irontla
# Earlier checker JARs for `fuzztla init --tool` (ADR 0032); `make clean` removes them.
CHECKERS_DIR ?= target/checkers
# A release tag of the tlc-build workflow, tlc-YYYYMMDD-<sha12>.
TLC_BUILD ?=
# An Apalache release version, such as 0.62.0.
APALACHE_VERSION ?=
# The Manyan revision that manyan-build builds (ADR 0033): a commit or a tag. v0.25.2.
MANYAN_REV ?= 1079cc73fed3ce2768e0c59d15ead30983f7755c
# The tla-rs revision that tla-rs-build builds (ADR 0033 §7): a commit or a tag. Main after
# v0.24.12, the first to track Cargo.lock, which the --locked build needs.
TLA_RS_REV ?= 3d9db21cd3fb171e175f7ca89f7e4cacd15c782b
# The everystate revision that everystate-build builds (ADR 0033): a commit or a tag. v0.4.7.
EVERYSTATE_REV ?= bebe03c3ca59a197176f4d373771cf75bcd0307e
# The tlx revision that tlx-build builds (ADR 0033): a commit or a tag. v0.2.1 development,
# the head of main on 2026-12-09.
TLX_REV ?= ca9b3aebfb29bb6699545a559f4ea6a6bf24edc5
# The ttla revision that ttla-build builds (ADR 0033): a commit or a tag. v0.11.0.
TTLA_REV ?= 26669a81f0df46769bec3d304581ce70db44f7a8
# The IronTLA revision that irontla-build builds (ADR 0033): a commit or a tag. v0.17.1.
IRONTLA_REV ?= 5b91dac5f619cbd7f8817953617c332ed7201331
# The directory of llvm-link, opt, llc and ld.lld for irontla-build. Ubuntu's llvm and lld
# packages install them in /usr/bin.
IRONTLA_LLVM_BIN ?= /usr/bin

.PHONY: compile test package verify run clean proofs community-modules tlc-build apalache-release \
	manyan-build tla-rs-build everystate-build tlx-build ttla-build irontla-build warpspec-build \
	architecture user-manual

compile:
	$(MVN) compile

test:
	$(MVN) test

package:
	$(MVN) package

verify:
	$(MVN) verify

run: package
	bin/fuzztla $(ARGS)

clean:
	$(MVN) clean

# Builds the architecture atlas (ADR 0022) into $(ATLAS_OUTPUT); open its index.html in a browser.
# Source links name the commit of HEAD.
architecture:
	$(MVN) -q test-compile dependency:build-classpath -Dmdep.outputFile=target/atlas-classpath.txt
	java -cp "target/test-classes:target/classes:$$(cat target/atlas-classpath.txt)" \
		io.github.tlaplus.hardening.architecture.AtlasMain \
		--output $(ATLAS_OUTPUT) --commit "$$(git rev-parse HEAD)"

# Builds the user manual from docs/manual into target/user (mkdocs.yml). Needs
# python3 -m pip install -r script/requirements-docs.txt.
user-manual:
	$(MKDOCS) build --strict

# Proves every rewrite rule (ADR 0017 §7) and every temporal rewrite rule (ADR 0027 §1).
# Variants resolves from Apalache's standard modules.
proofs:
	@mkdir -p target/tlapm
	$(TLAPM) --cache-dir target/tlapm -I src/main/resources/tla2sany/StandardModules \
		libraries/rewrites/RewritesProofs.tla libraries/rewrites/TemporalRewritesProofs.tla

# Downloads the latest CommunityModules.jar release and records its tag and commit in VERSION.
# Phony, so every run fetches the latest release; a corpus keeps the copy made by
# `fuzztla init --library libraries/community-modules.toml`.
community-modules:
	@mkdir -p $(COMMUNITY_MODULES_DIR)
	@set -eu; \
	tag=$$(curl -fsSI $(COMMUNITY_MODULES_REPO)/releases/latest \
		| sed -n 's|^[Ll]ocation: .*/releases/tag/\([^[:space:]]*\).*|\1|p'); \
	test -n "$$tag" || { echo "cannot determine the latest CommunityModules release" >&2; exit 1; }; \
	commit=$$(git ls-remote $(COMMUNITY_MODULES_REPO) "refs/tags/$$tag" "refs/tags/$$tag^{}" \
		| awk '{ sha = $$1 } END { print sha }'); \
	curl -fsSL -o $(COMMUNITY_MODULES_DIR)/CommunityModules.jar.part \
		$(COMMUNITY_MODULES_REPO)/releases/download/$$tag/CommunityModules.jar; \
	mv $(COMMUNITY_MODULES_DIR)/CommunityModules.jar.part $(COMMUNITY_MODULES_DIR)/CommunityModules.jar; \
	printf 'tag %s\ncommit %s\n' "$$tag" "$$commit" > $(COMMUNITY_MODULES_DIR)/VERSION; \
	echo "CommunityModules $$tag ($$commit) in $(COMMUNITY_MODULES_DIR)"

# Downloads the TLC build TLC_BUILD, which the tlc-build workflow published (ADR 0032),
# into $(CHECKERS_DIR) and verifies its checksum. It is not the latest TLC.
tlc-build:
	@set -eu; \
	echo "$(TLC_BUILD)" | grep -Eqx 'tlc-[0-9]{8}-[0-9a-f]{12}' \
		|| { echo "set TLC_BUILD to a release tag tlc-YYYYMMDD-<sha12>" >&2; exit 1; }; \
	jar=$(CHECKERS_DIR)/tla2tools-$(TLC_BUILD:tlc-%=%).jar; \
	url=$(HARDENING_REPO)/releases/download/$(TLC_BUILD)/tla2tools-$(TLC_BUILD:tlc-%=%).jar; \
	mkdir -p $(CHECKERS_DIR); \
	curl -fsSL -o $$jar.part $$url; \
	curl -fsSL -o $$jar.sha256 $$url.sha256; \
	expected=$$(cut -d ' ' -f 1 $$jar.sha256); \
	actual=$$(sha256sum $$jar.part | cut -d ' ' -f 1); \
	test "$$expected" = "$$actual" \
		|| { echo "checksum mismatch for $$jar.part: expected $$expected, got $$actual" >&2; exit 1; }; \
	mv $$jar.part $$jar; \
	echo "TLC $(TLC_BUILD) in $$jar"

# Downloads the Apalache release APALACHE_VERSION and extracts its JAR as
# $(CHECKERS_DIR)/apalache-$(APALACHE_VERSION).jar. Needs GNU tar.
apalache-release:
	@set -eu; \
	test -n "$(APALACHE_VERSION)" || { echo "set APALACHE_VERSION, such as 0.62.0" >&2; exit 1; }; \
	jar=$(CHECKERS_DIR)/apalache-$(APALACHE_VERSION).jar; \
	mkdir -p $(CHECKERS_DIR); \
	curl -fsSL $(APALACHE_REPO)/releases/download/v$(APALACHE_VERSION)/apalache-$(APALACHE_VERSION).tgz \
		| tar -xzO --wildcards '*/lib/apalache.jar' > $$jar.part; \
	test -s $$jar.part || { echo "no lib/apalache.jar in Apalache $(APALACHE_VERSION)" >&2; exit 1; }; \
	mv $$jar.part $$jar; \
	echo "Apalache $(APALACHE_VERSION) in $$jar"

# Shared checkout protocol for pinned native checker builds. Leaves src and rev in the recipe shell.
define checkout-checker
src=$(CHECKERS_DIR)/$(1)-src; \
mkdir -p $(CHECKERS_DIR); \
test -d $$src/.git || git clone -q $(2) $$src; \
git -C $$src fetch -q --tags origin; \
git -C $$src checkout -q --detach $(3); \
rev=$$(git -C $$src rev-parse HEAD);
endef

# Stages the executable $(2), built in src at rev, as $(CHECKERS_DIR)/$(1)/$(1), beside a VERSION
# file with the tag at rev, if any, and the commit. The path carries no revision, so the presets in
# generic/ name it and a pin bump changes only the *_REV variable (#518).
define stage-checker
dir=$(CHECKERS_DIR)/$(1); \
mkdir -p $$dir; \
cp $(2) $$dir/$(1); \
{ if tag=$$(git -C $$src describe --tags --exact-match 2>/dev/null); then echo "tag $$tag"; fi; \
	echo "commit $$rev"; } > $$dir/VERSION; \
echo "$(1) $$rev in $$dir"
endef

RUST_CHECKER_BUILD = cargo build --release --locked --manifest-path $$src/Cargo.toml

# Builds and stages a single Rust executable with the shared checkout protocol.
define build-rust-checker
@set -eu; \
$(call checkout-checker,$(1),$(2),$(3)) \
$(RUST_CHECKER_BUILD) --bin $(4); \
$(call stage-checker,$(1),$$src/target/release/$(4))
endef

# Builds Manyan at MANYAN_REV from a clone in $(CHECKERS_DIR)/manyan-src, and stages it in
# $(CHECKERS_DIR)/manyan/, for the generic checker (ADR 0033). A plain build: Manyan's
# profile-guided build would run its test suites. Needs git and a C11 compiler.
manyan-build:
	@set -eu; \
	$(call checkout-checker,manyan,$(MANYAN_REPO),$(MANYAN_REV)) \
	$(MAKE) -B -C $$src manyan PGO_TOOLS=; \
	$(call stage-checker,manyan,$$src/manyan)

# Builds tla-rs at TLA_RS_REV from a clone in $(CHECKERS_DIR)/tla-rs-src, and stages it in
# $(CHECKERS_DIR)/tla-rs/, for the generic checker (ADR 0033 §7). Needs git and cargo.
tla-rs-build:
	$(call build-rust-checker,tla-rs,$(TLA_RS_REPO),$(TLA_RS_REV),tla)

# Builds everystate at EVERYSTATE_REV from a clone in $(CHECKERS_DIR)/everystate-src, and stages
# it in $(CHECKERS_DIR)/everystate/, for the generic checker (ADR 0033). Needs git and cargo.
everystate-build:
	$(call build-rust-checker,everystate,$(EVERYSTATE_REPO),$(EVERYSTATE_REV),everystate)

# Builds tlx at TLX_REV, and stages it in $(CHECKERS_DIR)/tlx/, for the generic checker
# (ADR 0033). Needs git, cargo and a C compiler.
tlx-build:
	$(call build-rust-checker,tlx,$(TLX_REPO),$(TLX_REV),tlx)

# Builds ttla at TTLA_REV from a clone in $(CHECKERS_DIR)/ttla-src, and stages it in
# $(CHECKERS_DIR)/ttla/, for the generic checker (ADR 0033). Zero external dependencies.
# Needs git and Zig 0.16.0.
ttla-build:
	@set -eu; \
	$(call checkout-checker,ttla,$(TTLA_REPO),$(TTLA_REV)) \
	(cd $$src && $(ZIG) build -Doptimize=ReleaseSafe); \
	$(call stage-checker,ttla,$$src/zig-out/bin/ttla)

# Builds IronTLA at IRONTLA_REV from a clone in $(CHECKERS_DIR)/irontla-src, and stages it in
# $(CHECKERS_DIR)/irontla/, for the generic checker (ADR 0033). IronTLA is LLVM IR
# without libc, and its only Linux targets are x86-64 and RISC-V, so this builds the static
# x86-64 ELF on any host; it needs AVX2 to run. Needs git, and LLVM 18 or later with lld in
# IRONTLA_LLVM_BIN.
irontla-build:
	@set -eu; \
	$(call checkout-checker,irontla,$(IRONTLA_REPO),$(IRONTLA_REV)) \
	$(MAKE) -C $$src TARGET=x86_64-linux LLVM_BIN=$(abspath $(IRONTLA_LLVM_BIN)) \
		LD_LLD=$(abspath $(IRONTLA_LLVM_BIN))/ld.lld check-nostd; \
	$(call stage-checker,irontla,$$src/build/irontla-x86_64-linux)

# Builds the WarpSpec executable, which has the generator built in since v0.3.0, and stages it in
# $(CHECKERS_DIR)/warpspec/, for the generic checker.
warpspec-build:
	@set -eu; \
	$(call checkout-checker,warpspec,$(WARPSPEC_REPO),$(WARPSPEC_REV)) \
	$(RUST_CHECKER_BUILD) -p warpspec; \
	$(call stage-checker,warpspec,$$src/target/release/warpspec)
