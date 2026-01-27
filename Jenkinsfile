pipeline {
    agent any
    
    environment {
        REPO_URL = 'https://lab.ssafy.com/s14-webmobile1-sub1/S14P11D107.git'
        BRANCH = 'rtc-dev'
    }
    
    stages {
        stage('Checkout') {
            steps {
                git branch: "${BRANCH}",
                    url: "${REPO_URL}",
                    credentialsId: 'gitlab-credentials'
            }
        }
        
        stage('Stop Existing Container') {
            steps {
                sh '''
                    docker-compose -f docker-compose-light.yaml down || true
                '''
            }
        }
        
        stage('Deploy LiveKit') {
            steps {
                sh '''
                    docker-compose -f docker-compose-light.yaml up -d
                '''
            }
        }
        
        stage('Health Check') {
            steps {
                sh '''
                    sleep 5
                    docker ps | grep livekit-server
                '''
            }
        }
    }
    
    post {
        success {
            echo '✅ LiveKit deployed successfully'
        }
        failure {
            echo '❌ LiveKit deployment failed'
        }
    }
}