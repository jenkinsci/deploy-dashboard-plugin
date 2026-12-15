## Release

The plugin is released through GitHub Actions, as described in
[Setting up plugin releases through GitHub](https://www.jenkins.io/doc/developer/publishing/releasing-cd/) (JEP-229).

1. Label every pull request before merging it (`bug`, `enhancement`, `chore`, `dependencies`, ...).
   The release notes are generated from pull request titles and labels.
2. Wait until [ci.jenkins.io](https://ci.jenkins.io/job/Plugins/job/deploy-dashboard-plugin/) reports a successful build of `master`.
3. Open the [cd workflow](https://github.com/jenkinsci/deploy-dashboard-plugin/actions/workflows/cd.yaml) and click **Run workflow**.
   Tick **validate_only** to draft the release notes without releasing.

The workflow deploys the plugin to the Jenkins Artifactory, creates the Git tag and publishes the GitHub release.

Versions are generated and have the form `123.vabcdef456789`: the number of commits on `master` and the commit hash.
To see the version a release of the current commit would get:

```shell
./mvnw validate help:evaluate -Dexpression=project.version -Dset.changelist -Dignore.dirt -q -DforceStdout
```
