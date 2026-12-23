SHELL := bash
.SHELLFLAGS := -euo pipefail -c

.PHONY: help verify test lint debug bump bump-major bump-minor bump-patch

help:
	@printf '%s\n' \
	  'make verify       Run tests, lint, and assemble the debug APK' \
	  'make test         Run Android unit tests' \
	  'make lint         Run Android lint' \
	  'make debug        Assemble the debug APK' \
	  'make bump-major   Verify and set the next major app version' \
	  'make bump-minor   Verify and set the next minor app version' \
	  'make bump-patch   Verify and set the next patch app version'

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
	branch="$$(git branch --show-current)"; \
	if [[ "$$branch" != 'main' ]]; then \
	  echo 'Bump release versions from the main branch.' >&2; exit 1; \
	fi; \
	version="$$(sed -n 's/^appVersionName=//p' gradle.properties | tail -n 1 | tr -d '\r')"; \
	if [[ ! "$$version" =~ ^[0-9]+\.[0-9]+\.[0-9]+$$ ]]; then \
	  echo 'gradle.properties must define appVersionName as MAJOR.MINOR.PATCH.' >&2; exit 1; \
	fi; \
	latest="$$(git tag --list 'v[0-9]*' --sort=-version:refname | grep -E '^v[0-9]+\.[0-9]+\.[0-9]+$$' | head -n 1 || true)"; \
	if [[ -n "$$latest" && "$$version" != "$${latest#v}" ]]; then \
	  echo "appVersionName=$$version must match the latest release $$latest before bumping." >&2; exit 1; \
	fi; \
	IFS='.' read -r major minor patch <<< "$$version"; \
	case "$$part" in \
	  major) major=$$((major + 1)); minor=0; patch=0 ;; \
	  minor) minor=$$((minor + 1)); patch=0 ;; \
	  patch) patch=$$((patch + 1)) ;; \
	  *) echo "Invalid version bump: $$part" >&2; exit 2 ;; \
	esac; \
	next="$$major.$$minor.$$patch"; \
	sed -i "s/^appVersionName=.*/appVersionName=$$next/" gradle.properties; \
	echo "Set appVersionName=$$next. Commit and push to main; CI will create the signed release and attach its APK."
