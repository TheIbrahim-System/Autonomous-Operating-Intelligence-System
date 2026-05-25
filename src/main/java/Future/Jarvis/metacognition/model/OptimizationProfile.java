package Future.Jarvis.metacognition.model;

public class OptimizationProfile {

    private double promptTemperatureBias;
    private int memoryRetrievalLimit;
    private int planningDepthLimit;
    private int delegationParallelismLimit;
    private double predictionConfidenceBias;
    private double eventPriorityBias;

    public OptimizationProfile() {
        this.promptTemperatureBias = 0.0;
        this.memoryRetrievalLimit = 10;
        this.planningDepthLimit = 4;
        this.delegationParallelismLimit = 3;
        this.predictionConfidenceBias = 0.0;
        this.eventPriorityBias = 0.0;
    }

    public OptimizationProfile copy() {
        OptimizationProfile profile = new OptimizationProfile();
        profile.promptTemperatureBias = this.promptTemperatureBias;
        profile.memoryRetrievalLimit = this.memoryRetrievalLimit;
        profile.planningDepthLimit = this.planningDepthLimit;
        profile.delegationParallelismLimit = this.delegationParallelismLimit;
        profile.predictionConfidenceBias = this.predictionConfidenceBias;
        profile.eventPriorityBias = this.eventPriorityBias;
        return profile;
    }

    public double getPromptTemperatureBias() {
        return promptTemperatureBias;
    }

    public void setPromptTemperatureBias(double promptTemperatureBias) {
        this.promptTemperatureBias = promptTemperatureBias;
    }

    public int getMemoryRetrievalLimit() {
        return memoryRetrievalLimit;
    }

    public void setMemoryRetrievalLimit(int memoryRetrievalLimit) {
        this.memoryRetrievalLimit = memoryRetrievalLimit;
    }

    public int getPlanningDepthLimit() {
        return planningDepthLimit;
    }

    public void setPlanningDepthLimit(int planningDepthLimit) {
        this.planningDepthLimit = planningDepthLimit;
    }

    public int getDelegationParallelismLimit() {
        return delegationParallelismLimit;
    }

    public void setDelegationParallelismLimit(int delegationParallelismLimit) {
        this.delegationParallelismLimit = delegationParallelismLimit;
    }

    public double getPredictionConfidenceBias() {
        return predictionConfidenceBias;
    }

    public void setPredictionConfidenceBias(double predictionConfidenceBias) {
        this.predictionConfidenceBias = predictionConfidenceBias;
    }

    public double getEventPriorityBias() {
        return eventPriorityBias;
    }

    public void setEventPriorityBias(double eventPriorityBias) {
        this.eventPriorityBias = eventPriorityBias;
    }
}
