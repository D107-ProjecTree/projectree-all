pipeline {
    agent any
    
    environment {
        REPO_URL = 'https://lab.ssafy.com/s14-webmobile1-sub1/S14P11D107.git'
        BRANCH = 'rtc-dev'
        LIVEKIT_API_KEY = credentials('livekit-api-key')
        LIVEKIT_SECRET = credentials('livekit-secret')
    }
    
    stages {
        stage('Checkout') {
            steps {
                git branch: "${BRANCH}",
                    url: "${REPO_URL}",
                    credentialsId: 'gitlab-credentials'
            }
        }

        stage('Configure') {
            steps {
                sh '''
                    PUBLIC_IP=$(curl -s ifconfig.me)
                    sed -i "s|API_KEY_PLACEHOLDER|${LIVEKIT_API_KEY}|" livekit-light.yaml
                    sed -i "s|SECRET_PLACEHOLDER|${LIVEKIT_SECRET}|" livekit-light.yaml
                    sed -i "s|{LIVEKIT_PUBLIC_IP}|${PUBLIC_IP}|" livekit-light.yaml
                '''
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
                    PUBLIC_IP=$(curl -s ifconfig.me)
                    LIVEKIT_PUBLIC_IP=$PUBLIC_IP docker-compose -f docker-compose-light.yaml up -d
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