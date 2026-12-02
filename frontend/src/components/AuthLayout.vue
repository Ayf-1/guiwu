<template>
    <div class="auth-layout">
        <div class="left-section">
            <div class="content">
                <h2 class="title">归物</h2>
                <p class="text">捡到的东西有人找，丢掉的东西有人还。让每一件失物，都能找到回家的路。</p>
                <div class="logo-box">
                    <img :src="logoUrl" alt="归物" class="logo" />
                </div>
            </div>
        </div>
        <div class="right-section">
            <router-view></router-view>
        </div>
    </div>
</template>
<script setup>
const logoUrl = '/logo.svg'
</script>
<style scoped lang="scss">
.auth-layout {
    display: flex;
    .left-section {
        display: flex;
        justify-content: center;
        align-items: center;
        flex: 1;
        background: linear-gradient(90deg, rgb(47, 111, 94) 0%, rgb(38, 92, 78) 100%);
        height: 100vh;
        .content {
            display: flex;
            flex-direction: column;
            justify-content: center;
            align-items: center;
            .title {
                margin-bottom: 20px;
                font-size: 40px;
                font-weight: bold;
                color: #fff;
            }
            .text {
                margin-bottom: 20px;
                width: 460px;
                font-size: 20px;
                color: #fff;
                text-align: center;
                line-height: 1.7;
            }
            .logo-box {
                display: flex;
                justify-content: center;
                align-items: center;
                width: 160px;
                height: 160px;
                border-radius: 50%;
                border: 2px solid rgba(255, 255, 255, 0.2);
                background: linear-gradient(135deg, rgba(255, 255, 255, 0.15) 0%, rgba(255, 255, 255, 0.05) 100%);
                box-shadow: 0 15px 35px rgba(0, 0, 0, 0.1), inset 0 1px 0 rgba(255, 255, 255, 0.3);
                .logo {
                    width: 90px;
                    height: 90px;
                }
            }
        }
    }
    .right-section {
        display: flex;
        justify-content: center;
        align-items: center;
        flex: 1;
        height: 100vh;
        background-color: #fff;
    }
}
</style>
