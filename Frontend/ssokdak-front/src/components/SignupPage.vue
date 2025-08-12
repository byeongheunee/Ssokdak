<template>
  <div class="signup-page">
    <!-- Header Component -->
    <Header :isLoggedIn="false" @navigate="handleNavigation" @login="handleLogin" @signup="handleSignup" />
    
    <!-- Signup Content -->
    <div class="signup-content">
      <!-- Logo Section -->
      <div class="logo-section">
        <img class="logo-image" src="/images/logo.png" alt="SSOKDAK Logo" />
      </div>
      
      <!-- Agreement Form -->
      <div class="agreement-form-container">
        <!-- Agreement Items -->
        <div class="agreement-section">
          <!-- 개별 동의 항목들 -->
          <div class="individual-agreements">
            <!-- 전체 동의 -->
            <div class="agreement-item all-agree">
              <div class="checkbox-text-wrapper">
                <input 
                  type="checkbox" 
                  id="agreeAll" 
                  v-model="allAgreed" 
                  @change="toggleAllAgreement"
                  class="agreement-checkbox"
                />
                <label for="agreeAll" class="checkbox-label">
                  <svg v-if="allAgreed" class="check-icon" viewBox="0 0 24 24">
                    <path d="M9 16.17L4.83 12l-1.42 1.41L9 19 21 7l-1.41-1.41z"/>
                  </svg>
                </label>
                <span class="agreement-title">전체 동의하기</span>
              </div>
              <p class="agreement-description">
                실명 인증된 아이디로 가입, 위치기반서비스 이용약관(선택), 이벤트 · 혜택 정보 수신(선택) 동의를 포함합니다.
              </p>
            </div>
            <!-- 쏙닥 이용약관 -->
            <div class="agreement-item">
              <div class="checkbox-wrapper">
                <input 
                  type="checkbox" 
                  id="termsOfService" 
                  v-model="agreements.termsOfService"
                  @change="updateAllAgreement"
                  class="agreement-checkbox"
                />
                <label for="termsOfService" class="checkbox-label">
                  <svg v-if="agreements.termsOfService" class="check-icon" viewBox="0 0 24 24">
                    <path d="M9 16.17L4.83 12l-1.42 1.41L9 19 21 7l-1.41-1.41z"/>
                  </svg>
                </label>
              </div>
              <div class="agreement-content">
                <div class="agreement-title-row">
                  <span class="agreement-title">쏙닥 이용약관</span>
                  <span class="required-tag">[필수]</span>
                </div>
              </div>
            </div>

            <!-- 상세 내용 박스 -->
            <div class="agreement-detail-box">
              <div class="agreement-detail-content">
                <h4>제1조 (목적)</h4>
                <p>본 약관은 쏙닥(이하 "회사")이 제공하는 아이 돌봄 서비스 및 관련 제반 서비스의 이용과 관련하여 회사와 회원간의 권리, 의무 및 책임사항, 기타 필요한 사항을 규정함을 목적으로 합니다.</p>
                
                <h4>제2조 (정의)</h4>
                <p>1. "서비스"란 회사가 제공하는 아이 돌봄, 실시간 모니터링, 성장 기록, 이상행동 감지, 음성 인식 등의 서비스를 의미합니다.<br>
                2. "회원"이란 본 약관에 동의하고 회사와 서비스 이용계약을 체결한 개인 또는 법인을 의미합니다.<br>
                3. "계정"이란 서비스 이용을 위해 회원이 설정한 고유한 식별자를 의미합니다.<br>
                4. "콘텐츠"란 회사가 서비스를 통해 제공하는 모든 정보, 데이터, 텍스트, 이미지, 영상 등을 의미합니다.</p>
                
                <h4>제3조 (서비스의 제공)</h4>
                <p>1. 회사는 회원에게 다음과 같은 서비스를 제공합니다:<br>
                - 24시간 실시간 아이 돌봄 및 모니터링 서비스<br>
                - AI 기반 이상행동 정밀 감지 서비스<br>
                - 아이 성장 기록 및 분석 리포트 제공<br>
                - 부모-자녀 소통 지원 및 음성 인식 서비스<br>
                - 응급상황 알림 및 대응 서비스<br>
                - 맞춤형 육아 정보 및 상담 서비스<br>
                - 기타 회사가 정하는 부가 서비스</p>
                
                <h4>제4조 (회원가입 및 계정관리)</h4>
                <p>1. 회원가입은 만 19세 이상의 성인만 가능합니다.<br>
                2. 회원은 실명으로 가입하여야 하며, 허위정보 제공 시 서비스 이용이 제한될 수 있습니다.<br>
                3. 회원은 계정정보를 안전하게 관리할 책임이 있으며, 타인에게 양도하거나 대여할 수 없습니다.</p>
                
                <h4>제5조 (회원의 의무)</h4>
                <p>1. 회원은 서비스 이용 시 관계 법령과 본 약관을 준수해야 합니다.<br>
                2. 회원은 타인의 권리를 침해하거나 서비스의 정상적인 운영을 방해하는 행위를 해서는 안 됩니다.<br>
                3. 회원은 서비스를 통해 얻은 정보를 회사의 사전 승낙 없이 복제, 송신, 출판, 배포, 방송 기타 방법에 의하여 영리목적으로 이용하거나 제3자에게 이용하게 하여서는 안 됩니다.</p>
                
                <h4>제6조 (서비스 이용료)</h4>
                <p>1. 서비스 이용료는 회사가 정한 요금표에 따릅니다.<br>
                2. 이용료는 매월 선불로 결제하며, 결제일 기준으로 서비스가 제공됩니다.<br>
                3. 서비스 중도 해지 시 환불 정책은 별도 약관에 따릅니다.</p>
                
                <h4>제7조 (서비스 중단)</h4>
                <p>1. 회사는 컴퓨터 등 정보통신설비의 보수점검, 교체, 고장, 통신두절 등의 사유가 발생한 경우에는 서비스 제공을 일시적으로 중단할 수 있습니다.<br>
                2. 천재지변, 비상사태, 정전, 서비스 설비의 장애 등으로 정상적인 서비스 이용에 지장이 있는 경우 서비스를 중단할 수 있습니다.</p>
              </div>
            </div>

            <!-- 개인정보 수집 및 이용 -->
            <div class="agreement-item">
              <div class="checkbox-wrapper">
                <input 
                  type="checkbox" 
                  id="privacyPolicy" 
                  v-model="agreements.privacyPolicy"
                  @change="updateAllAgreement"
                  class="agreement-checkbox"
                />
                <label for="privacyPolicy" class="checkbox-label">
                  <svg v-if="agreements.privacyPolicy" class="check-icon" viewBox="0 0 24 24">
                    <path d="M9 16.17L4.83 12l-1.42 1.41L9 19 21 7l-1.41-1.41z"/>
                  </svg>
                </label>
              </div>
              <div class="agreement-content">
                <div class="agreement-title-row">
                  <span class="agreement-title">개인정보 수집 및 이용</span>
                  <span class="required-tag">[필수]</span>
                </div>
              </div>
            </div>

            <!-- 상세 내용 박스 -->
            <div class="agreement-detail-box">
              <div class="agreement-detail-content">
                <h4>1. 수집하는 개인정보 항목</h4>
                <p>• 필수항목: 성명, 생년월일, 성별, 이메일, 휴대전화번호, 주소<br>
                • 아이 정보: 아이 이름, 생년월일, 성별, 특이사항(알레르기, 질병 등)<br>
                • 서비스 이용 정보: 접속 IP, 쿠키, 서비스 이용기록, 접속로그<br>
                • 결제 정보: 결제수단 정보, 결제기록<br>
                • 선택항목: 비상연락처, 가족관계, 직업</p>
                
                <h4>2. 개인정보 수집 및 이용목적</h4>
                <p>• 서비스 제공 및 계약 이행: 아이 돌봄 서비스, 모니터링, 성장기록 관리<br>
                • 회원관리: 본인확인, 회원자격 유지·관리, 서비스 부정이용 방지<br>
                • 고객상담: 민원처리, 고지사항 전달, 분쟁조정을 위한 기록보존<br>
                • 마케팅 및 광고: 신규 서비스 개발 및 맞춤 서비스 제공, 이벤트 및 광고성 정보 제공<br>
                • 서비스 개선: 이용현황 분석, 서비스 개선 및 신규 서비스 개발</p>
                
                <h4>3. 개인정보 보유 및 이용기간</h4>
                <p>• 회원탈퇴 시까지 (단, 관계법령에 따라 보존이 필요한 경우 해당 기간까지 보존)<br>
                • 계약 또는 청약철회 등에 관한 기록: 5년 (전자상거래법)<br>
                • 대금결제 및 재화 등의 공급에 관한 기록: 5년 (전자상거래법)<br>
                • 소비자의 불만 또는 분쟁처리에 관한 기록: 3년 (전자상거래법)<br>
                • 접속에 관한 기록보존: 3개월 (통신비밀보호법)</p>
                
                <h4>4. 개인정보 제3자 제공</h4>
                <p>회사는 원칙적으로 회원의 개인정보를 제3자에게 제공하지 않습니다. 다만, 다음의 경우에는 예외로 합니다:<br>
                • 회원이 사전에 동의한 경우<br>
                • 법령의 규정에 의거하거나, 수사 목적으로 법령에 정해진 절차와 방법에 따라 수사기관의 요구가 있는 경우<br>
                • 통계작성, 학술연구 또는 시장조사를 위하여 필요한 경우로서 특정 개인을 알아볼 수 없는 형태로 제공하는 경우</p>
                
                <h4>5. 개인정보 처리 위탁</h4>
                <p>회사는 서비스 향상을 위해서 아래와 같이 개인정보를 위탁하고 있으며, 관계 법령에 따라 위탁계약 시 개인정보가 안전하게 관리될 수 있도록 필요한 사항을 규정하고 있습니다:<br>
                • 결제처리: KG이니시스, 나이스페이먼츠 등<br>
                • 문자발송: 알리고, KT 등<br>
                • 이메일발송: 센드그리드, 아마존 SES 등</p>
              </div>
            </div>

            <!-- 개인정보 수집 및 이용 (선택) -->
            <div class="agreement-item">
              <div class="checkbox-wrapper">
                <input 
                  type="checkbox" 
                  id="privacyPolicyOptional" 
                  v-model="agreements.privacyPolicyOptional"
                  @change="updateAllAgreement"
                  class="agreement-checkbox"
                />
                <label for="privacyPolicyOptional" class="checkbox-label">
                  <svg v-if="agreements.privacyPolicyOptional" class="check-icon" viewBox="0 0 24 24">
                    <path d="M9 16.17L4.83 12l-1.42 1.41L9 19 21 7l-1.41-1.41z"/>
                  </svg>
                </label>
              </div>
              <div class="agreement-content">
                <div class="agreement-title-row">
                  <span class="agreement-title">개인정보 수집 및 이용</span>
                  <span class="optional-tag">[선택]</span>
                </div>
                <div class="agreement-subtitle-container">
                  <p class="agreement-subtitle">· 이벤트 · 혜택 정보 수신</p>
                </div>
              </div>
            </div>

            <!-- 상세 내용 박스 -->
            <div class="agreement-detail-box">
              <div class="agreement-detail-content">
                <h4>1. 수집하는 개인정보 항목</h4>
                <p>• 필수항목: 이메일, 휴대전화번호 (마케팅 정보 발송용)<br>
                • 선택항목: 성별, 연령대, 자녀 수, 관심분야<br>
                • 서비스 이용 정보: 접속기록, 이용패턴, 선호도 분석 데이터</p>
                
                <h4>2. 개인정보 수집 및 이용목적</h4>
                <p>• 신규 서비스 및 이벤트 정보 안내<br>
                • 할인 혜택 및 프로모션 정보 제공 (쿠폰, 특가 상품 등)<br>
                • 맞춤형 광고 및 콘텐츠 제공 (개인화된 육아 정보, 제품 추천)<br>
                • 설문조사 및 시장조사 참여 안내<br>
                • 신제품 출시 정보 및 베타 테스트 참여 기회 제공<br>
                • 계절별/연령별 맞춤 정보 제공 (생일 축하, 성장 단계별 팁)<br>
                • 파트너사 제휴 혜택 및 할인 정보 제공</p>
                
                <h4>3. 개인정보 보유 및 이용기간</h4>
                <p>• 동의철회 시 또는 회원탈퇴 시까지<br>
                • 마케팅 목적으로만 사용되며, 언제든지 수신거부 가능<br>
                • 이용자가 수신거부 의사를 표시한 경우 즉시 삭제<br>
                • 법령에서 정한 경우를 제외하고는 목적 달성 시 즉시 삭제</p>
                
                <h4>4. 동의거부 권리 및 불이익</h4>
                <p>• 본 동의는 선택사항으로, 거부하셔도 쏙닥 서비스 이용에는 전혀 제한이 없습니다.<br>
                • 다만, 다음과 같은 혜택을 받으실 수 없습니다:<br>
                &nbsp;&nbsp;- 신규 서비스 및 이벤트 정보<br>
                &nbsp;&nbsp;- 할인 쿠폰 및 특가 상품 정보<br>
                &nbsp;&nbsp;- 맞춤형 육아 정보 및 콘텐츠<br>
                &nbsp;&nbsp;- 파트너사 제휴 혜택</p>
                
                <h4>5. 수신거부 방법</h4>
                <p>• 이메일 하단의 '수신거부' 링크 클릭<br>
                • 문자메시지 하단의 '무료거부 080-000-0000' 번호로 전화<br>
                • 쏙닥 고객센터 1588-0000 전화 또는 help@ssokdak.com 이메일 문의<br>
                • 쏙닥 앱/웹사이트 > 마이페이지 > 알림설정에서 직접 변경<br>
                • 카카오톡 채널에서 '수신거부' 메시지 전송</p>
                
                <h4>6. 마케팅 정보 제공 방법</h4>
                <p>• 이메일을 통한 뉴스레터 및 이벤트 정보<br>
                • SMS/MMS를 통한 긴급 할인 정보 및 이벤트 알림<br>
                • 쏙닥 앱 푸시 알림을 통한 실시간 정보 제공<br>
                • 카카오톡 알림톡을 통한 맞춤 정보 제공</p>
              </div>
            </div>
          </div>
        </div>
        
        <!-- 다음 버튼 -->
        <div class="button-section">
          <button 
            class="next-btn" 
            :disabled="!canProceed"
            @click="goToNextStep"
          >
            다음
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import Header from './Header.vue'

export default {
  name: 'SignupPage',
  components: {
    Header
  },
  data() {
    return {
      allAgreed: false,
      agreements: {
        termsOfService: false,
        privacyPolicy: false,
        privacyPolicyOptional: false
      }
    }
  },
  computed: {
    canProceed() {
      // 필수 항목들이 모두 동의되었는지 확인
      return this.agreements.termsOfService && this.agreements.privacyPolicy
    }
  },
  methods: {
    handleNavigation(pageIndex) {
      // 메인페이지로 이동하면서 해당 섹션으로 스크롤
      this.$emit('navigate-to-main', pageIndex)
    },
    handleLogin() {
      // 로그인 페이지로 이동
      this.$emit('show-login')
    },
    handleSignup() {
      // 이미 회원가입 페이지에 있으므로 아무것도 하지 않음
    },
    toggleAllAgreement() {
      // 전체 동의 체크박스가 변경될 때
      this.agreements.termsOfService = this.allAgreed
      this.agreements.privacyPolicy = this.allAgreed
      this.agreements.privacyPolicyOptional = this.allAgreed
    },
    updateAllAgreement() {
      // 개별 체크박스가 변경될 때 전체 동의 상태 업데이트
      this.allAgreed = this.agreements.termsOfService && 
                      this.agreements.privacyPolicy && 
                      this.agreements.privacyPolicyOptional
    },
    goToNextStep() {
      if (this.canProceed) {
        // 다음 단계로 이동 (두 번째 회원가입 페이지)
        this.$emit('show-signup-step2')
      }
    }
  }
}
</script>

<style scoped>
.signup-page {
  min-height: 100vh;
  width: 100vw;
  display: flex;
  flex-direction: column;
  background-color: #ffffff;
}

.signup-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  padding: 2rem;
  width: 100%;
  gap: 3rem;
  padding-top: 6rem;
}

/* Logo Section */
.logo-section {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 1rem;
}

.logo-image {
  width: 150px;
  height: 150px;
  object-fit: contain;
}

/* Agreement Form */
.agreement-form-container {
  width: 100%;
  max-width: 600px;
  display: flex;
  flex-direction: column;
  gap: 2rem;
}

.agreement-section {
  display: flex;
  flex-direction: column;
  gap: 1.5rem;
}

/* Agreement Items */
.agreement-item {
  display: flex;
  align-items: flex-start;
  gap: 1rem;
  padding: 0.5rem 0;
}

.all-agree {
  display: flex;
  flex-direction: column;
  gap: 1rem;
  width: 100%;
}

.all-agree-content {
  width: 100%;
}

.individual-agreements {
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

/* Checkbox Styling */
.checkbox-wrapper {
  position: relative;
  display: flex;
  align-items: center;
}

.checkbox-text-wrapper {
  display: flex;
  align-items: center;
  gap: 1rem;
}

.agreement-checkbox {
  display: none;
}

.checkbox-label {
  width: 24px;
  height: 24px;
  border: 2px solid #e0e0e0;
  border-radius: 4px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.3s ease;
  background-color: white;
  flex-shrink: 0;
}

.agreement-checkbox:checked + .checkbox-label {
  background-color: #07294e;
  border-color: #07294e;
}

.check-icon {
  width: 16px;
  height: 16px;
  fill: white;
}

/* Agreement Content */
.agreement-content {
  flex: 1;
}

.agreement-title {
  font-size: 1.1rem;
  font-weight: 600;
  color: #333;
  font-family: 'Pretendard';
}

.all-agree .agreement-title {
  font-size: 1.3rem;
  font-weight: 700;
}

.agreement-description {
  text-align: left;
  margin-top: 0.5rem;
  margin-bottom: 0;
  font-size: 0.9rem;
  color: #666;
  line-height: 1.4;
  font-family: 'Pretendard';
}

.agreement-title-row {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  line-height: 1.5;
}

.required-tag {
  font-size: 0.8rem;
  color: #ff4757;
  font-weight: 500;
}

.optional-tag {
  font-size: 0.8rem;
  color: #07294e;
  font-weight: 500;
}

.agreement-subtitle-container {
  width: 100%;
  text-align: left;
}

.agreement-subtitle {
  margin-top: 0.3rem;
  font-size: 0.9rem;
  color: #666;
  font-family: 'Pretendard';
}

/* Agreement Detail Box */
.agreement-detail-box {
  height: 120px;
  border: 1px solid #e0e0e0;
  border-radius: 8px;
  background-color: #f8f9fa;
  margin: 0.5rem 0 1rem 0;
  padding: 1rem;
  overflow-y: auto;
}

.agreement-detail-content {
  font-family: 'Pretendard';
  line-height: 1.5;
}

.agreement-detail-content h4 {
  font-size: 0.9rem;
  font-weight: 600;
  color: #07294e;
  margin: 0.8rem 0 0.4rem 0;
}

.agreement-detail-content h4:first-child {
  margin-top: 0;
}

.agreement-detail-content p {
  font-size: 0.8rem;
  color: #555;
  margin: 0 0 0.6rem 0;
  line-height: 1.4;
}

.agreement-detail-content p:last-child {
  margin-bottom: 0;
}

/* Button Section */
.button-section {
  display: flex;
  justify-content: center;
  margin-top: 1rem;
}

.next-btn {
  width: 200px;
  height: 50px;
  border: none;
  border-radius: 25px;
  background-color: #07294e;
  color: white;
  font-size: 1.1rem;
  font-weight: 600;
  font-family: 'Pretendard';
  cursor: pointer;
  transition: background-color 0.3s ease;
}

.next-btn:hover:not(:disabled) {
  background-color: #0a3a5f;
}

.next-btn:disabled {
  background-color: #ccc;
  cursor: not-allowed;
}

/* Responsive Design */
@media (max-width: 768px) {
  .signup-content {
    padding: 1rem;
    gap: 1.5rem;
  }
  
  .logo-image {
    width: 120px;
    height: 120px;
  }
  
  .agreement-form-container {
    max-width: 500px;
  }
  
  .agreement-item.all-agree {
    padding: 0.5rem 0;
  }
  
  .agreement-detail-box {
    height: 100px;
  }
}

@media (max-width: 480px) {
  .signup-content {
    padding: 1rem 0.5rem;
  }
  
  .agreement-form-container {
    max-width: 400px;
  }
  
  .logo-image {
    width: 100px;
    height: 100px;
  }
  
  .next-btn {
    width: 150px;
    height: 45px;
    font-size: 1rem;
  }
}
</style>