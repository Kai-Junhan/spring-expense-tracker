# Branching model

The main branch holds verified work. Start each new feature from main using feature/<purpose>, keep changes focused, run ./gradlew clean build, push the branch and open a GitHub pull request. Review the diff and check results before merging. Use normal merge commits to retain branch boundaries. Never rewrite published history.

Planned pull requests: domain validation; durable storage; CLI and monthly summaries; tests and quality checks. These are a forward plan, not a claim that any PR has already occurred. The initial assisted implementation is recorded honestly as such; do not split finished work into retrospective feature commits to simulate development.

Once a GitHub repository is available, do further changes in real feature branches and merge through PRs. At least four real feature PRs are required by the brief. Existing implementation alone does not satisfy that requirement.
