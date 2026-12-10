package org.jenkinsci.plugins.environmentdashboard;

import static org.junit.jupiter.api.Assertions.assertEquals;

import hudson.model.FreeStyleBuild;
import hudson.model.FreeStyleProject;
import hudson.util.FormValidation;
import java.util.List;
import org.jenkinsci.plugins.workflow.cps.CpsFlowDefinition;
import org.jenkinsci.plugins.workflow.job.WorkflowJob;
import org.jenkinsci.plugins.workflow.job.WorkflowRun;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

@WithJenkins
class DeploymentTest {

    @Test
    void freeStyleConfigFormKeepsValues(JenkinsRule j) throws Exception {
        FreeStyleProject job = j.createFreeStyleProject();
        job.getBuildersList().add(new Deployment("staging", "2.0.0"));

        j.configRoundtrip(job);

        Deployment step = job.getBuildersList().get(Deployment.class);
        assertEquals("staging", step.getEnv());
        assertEquals("2.0.0", step.getBuildNumber());
    }

    @Test
    void freeStyleBuildExpandsVariables(JenkinsRule j) throws Exception {
        FreeStyleProject job = j.createFreeStyleProject("app");
        job.getBuildersList().add(new Deployment("${JOB_NAME}-staging", "1.0.${BUILD_NUMBER}"));

        FreeStyleBuild build = j.buildAndAssertSuccess(job);

        Deployment.DeploymentAction action = build.getAction(Deployment.DeploymentAction.class);
        assertEquals("app-staging", action.getEnv());
        assertEquals("1.0.1", action.getBuildNumber());
    }

    @Test
    void pipelineValuesAreRecordedAsGiven(JenkinsRule j) throws Exception {
        WorkflowJob job = j.createProject(WorkflowJob.class, "pipeline");
        job.setDefinition(new CpsFlowDefinition(
                "node { addDeployToDashboard(env: 'production', buildNumber: '1.0.$BUILD_NUMBER') }", true));

        WorkflowRun run = j.buildAndAssertSuccess(job);

        assertEquals("1.0.$BUILD_NUMBER", run.getAction(Deployment.DeploymentAction.class).getBuildNumber());
    }

    @Test
    void viewSkipsDeploymentsWithoutEnvironment(JenkinsRule j) throws Exception {
        FreeStyleProject broken = j.createFreeStyleProject("broken");
        broken.getBuildersList().add(new Deployment(null, "1.0.0"));
        j.buildAndAssertSuccess(broken);
        FreeStyleProject blank = j.createFreeStyleProject("blank");
        blank.getBuildersList().add(new Deployment(" ", "1.0.0"));
        j.buildAndAssertSuccess(blank);
        FreeStyleProject healthy = j.createFreeStyleProject("healthy");
        healthy.getBuildersList().add(new Deployment("staging", "2.0.0"));
        j.buildAndAssertSuccess(healthy);

        DeploymentView view = new DeploymentView("deployments");
        j.jenkins.addView(view);
        view.setIncludeRegex(".*");

        List<DeploymentView.Unit> units = view.getUnits(view.getItems());
        assertEquals(1, units.size());
        assertEquals("healthy", units.get(0).getJob().getName());
    }

    @Test
    void formRequiresBothFields(JenkinsRule j) {
        Deployment.DescriptorImpl descriptor = j.jenkins.getDescriptorByType(Deployment.DescriptorImpl.class);
        assertEquals(FormValidation.Kind.ERROR, descriptor.doCheckEnv("").kind);
        assertEquals(FormValidation.Kind.ERROR, descriptor.doCheckBuildNumber(" ").kind);
        assertEquals(FormValidation.Kind.OK, descriptor.doCheckEnv("staging").kind);
    }
}
