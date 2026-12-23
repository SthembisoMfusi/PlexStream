SHELL := bash
.SHELLFLAGS := -euo pipefail -c

.PHONY: help verify test lint debug bump bump-major bump-minor bump-patch publish

help:
	@printf '%s\n' \
	  'make verify       Run tests, lint, and assemble the debug APK' \
	  'make test         Run Android unit tests' \
	  'make lint         Run Android lint' \
	  'make debug        Assemble the debug APK' \
	  'make bump-major   Verify and create the next major version tag' \
	  'make bump-minor   Verify and create the next minor version tag' \
	  'make bump-patch   Verify and create the next patch version tag' \
	  'make publish      Push the version tag at HEAD to origin and trigger release'

verify:
	bash ./gradlew --no-daemon verify

test:
	bash ./gradlew --no-daemon :app:testDebugUnitTest

lint:
	bash ./gradlew --no-daemon :app:lintDebug

debug:
	bash ./gradlew --no-daemon :app:assembleDebug

bump-major: verify
	@$(MAKE) --no-print-directory bump PART=major

bump-minor: verify
	@$(MAKE) --no-print-directory bump PART=minor

bump-patch: verify
	@$(MAKE) --no-print-directory bump PART=patch

bump:
	@set -euo pipefail; \
	part='$(PART)'; \
	if [[ -z "$$part" ]]; then \
	  echo 'Choose bump-major, bump-minor, or bump-patch.' >&2; exit 2; \
	fi; \
	if [[ -n "$$(git status --porcelain)" ]]; then \
	  echo 'Commit or stash changes before creating a release tag.' >&2; exit 1; \
	fi; \
	branch="$$(git branch --show-current)"; \
	if [[ "$$branch" != 'main' ]]; then \
	  echo 'Create release tags from the main branch.' >&2; exit 1; \
	fi; \
	latest="$$(git tag --list 'v[0-9]*' --sort=-version:refname | grep -E '^v[0-9]+\.[0-9]+\.[0-9]+$$' | head -n 1 || true)"; \
	if [[ -z "$$latest" ]]; then latest='v0.0.0'; fi; \
	version="$$(printf '%s' "$$latest" | cut -c 2-)"; \
	IFS='.' read -r major minor patch <<< "$$version"; \
	case "$$part" in \
	  major) major=$$((major + 1)); minor=0; patch=0 ;; \
	  minor) minor=$$((minor + 1)); patch=0 ;; \
	  patch) patch=$$((patch + 1)) ;; \
	  *) echo "Invalid version bump: $$part" >&2; exit 2 ;; \
	esac; \
	tag="v$$major.$$minor.$$patch"; \
	if git rev-parse --verify --quiet "refs/tags/$$tag" >/dev/null; then \
	  echo "Tag $$tag already exists." >&2; exit 1; \
	fi; \
	git tag -a "$$tag" -m "PlexStream $$tag"; \
	echo "Created local tag $$tag. Review it, then run 'make publish' to start the release."

publish:
	@set -euo pipefail; \
	if [[ -n "$$(git status --porcelain)" ]]; then \
	  echo 'Commit or stash changes before publishing a release.' >&2; exit 1; \
	fi; \
	branch="$$(git branch --show-current)"; \
	if [[ "$$branch" != 'main' ]]; then \
	  echo 'Publish release tags from the main branch.' >&2; exit 1; \
	fi; \
	tag="$$(git describe --tags --exact-match --match 'v[0-9]*' HEAD 2>/dev/null || true)"; \
	if [[ ! "$$tag" =~ ^v[0-9]+\.[0-9]+\.[0-9]+$$ ]]; then \
	  echo 'HEAD must have an exact vMAJOR.MINOR.PATCH tag.' >&2; exit 1; \
	fi; \
	git push origin "$$tag"; \
	echo "Pushed $$tag. GitHub Actions will build and publish its release."
