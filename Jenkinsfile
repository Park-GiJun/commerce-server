pipeline {
    agent any

    parameters {
        string(name: 'SERVICE', defaultValue: 'changed', description: 'changed(지난 배포 DEPLOYED_COMMIT 뒤로 바뀐 것만) | all | 쉼표 목록 (예: order-service,api-gateway). 대상 이름은 deploy/README.md')
        string(name: 'TAG', defaultValue: '', description: '비우면 HEAD 를 빌드 · push 해 배포한다. VERSION(예: 0.1.3)을 주면 빌드하지 않고 그 태그를 pull 해 되돌린다 (SERVICE 는 쉼표 목록 또는 all)')
        booleanParam(name: 'LOCAL_BUILD', defaultValue: false, description: '빌드 서버(env COMMERCE_BUILDER)를 쓰지 않고 이 호스트에서 이미지를 빌드한다. 빌드 서버가 꺼져 있거나 닿지 않을 때 쓴다 (ADR-0014)')
    }

    options {
        disableConcurrentBuilds()
        timeout(time: 60, unit: 'MINUTES')
    }

    environment {
        DOCKER_CONFIG = "${WORKSPACE}/.docker-ci"
    }

    stages {
        stage('Deploy') {
            steps {
                withCredentials([
                    file(credentialsId: 'commerce-server-env', variable: 'ENV_FILE'),
                    usernamePassword(credentialsId: 'commerce-registry', usernameVariable: 'REGISTRY_USER', passwordVariable: 'REGISTRY_TOKEN'),
                ]) {
                    sh '''
                        mkdir -p "$DOCKER_CONFIG"
                        printf '%s' "$REGISTRY_TOKEN" | docker login git.gijun.net -u "$REGISTRY_USER" --password-stdin
                        if [ "$LOCAL_BUILD" = "true" ]; then unset COMMERCE_BUILDER; fi
                        if [ -n "$TAG" ]; then
                            bash deploy/deploy.sh --env-file "$ENV_FILE" --tag "$TAG" "$SERVICE"
                        else
                            bash deploy/deploy.sh --env-file "$ENV_FILE" "$SERVICE"
                        fi
                    '''
                }
            }
        }
    }

    post {
        always {
            sh 'docker logout git.gijun.net >/dev/null 2>&1 || true; rm -rf "$DOCKER_CONFIG"'
        }
    }
}
