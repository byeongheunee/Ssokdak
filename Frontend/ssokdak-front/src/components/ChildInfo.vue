<template>
  <div class="child-info-page">
    <!-- Header Component -->
    <Header :isLoggedIn="true" @navigate="handleNavigation" @navigateToPage="handlePageNavigation" @login="handleLogin" @signup="handleSignup" />
    
    <!-- Main Content -->
    <div class="main-container">
      <!-- Page Title -->
      <div class="page-title">
        <h1>안녕하세요, 김싸피님!</h1>
        <div class="title-underline"></div>
      </div>
      
      <!-- Content Section - No Children -->
      <div v-if="!hasChildInfo" class="content-section">
        <!-- Angel Image -->
        <div class="angel-image-container">
          <img src="/images/baby_angel.png" alt="Baby Angel" class="angel-image" />
        </div>
        
        <!-- Message Text -->
        <div class="message-text">
          아기 천사를 기다리고 있어요
        </div>
        
        <!-- Register Button -->
        <div class="button-container">
          <button class="register-button" @click="handleRegister">
            등록하기
          </button>
        </div>
      </div>

      <!-- Content Section - Has Children -->
      <div v-else class="content-section">
        <div class="children-grid">
          <!-- Existing Children Cards -->
          <div 
            v-for="child in paginatedChildren" 
            :key="child.id" 
            class="child-card"
          >
            <div class="card-header">
              <div class="card-menu" :class="{ active: showCardMenu === child.id }" @click.stop="toggleCardMenu(child.id)">
                <span></span>
                <span></span>
                <span></span>
              </div>
              
              <!-- 수정/삭제 메뉴 -->
              <div v-if="showCardMenu === child.id" class="card-actions" @click.stop>
                <button class="action-btn edit-btn" @click="editChild(child)">수정</button>
                <button class="action-btn delete-btn" @click="deleteChild(child.id)">삭제</button>
              </div>
            </div>
            
            <div class="card-content" @click="goToDashboard(child.id)">
              <!-- Child Profile Image -->
              <div class="child-image-container">
                <img :src="child.profileImage" :alt="child.name" class="child-image" />
              </div>
              
              <!-- Child Name -->
              <h3 class="child-name">{{ child.name }}</h3>
              
              <!-- Child Info -->
              <div class="child-info">
                <p class="wake-word">등록 인형 : {{ child.wakeWord }}</p>
                <p class="detection-keywords">감지어 : {{ child.keywords.join(' / ') }}</p>
              </div>
            </div>
          </div>

          <!-- Add New Child Card -->
          <div v-if="showAddCard" class="child-card add-card" @click="handleRegister">
            <div class="add-card-content">
              <div class="add-icon">
                <svg width="60" height="60" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
                  <path d="M12 5V19M5 12H19" stroke="#ccc" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
                </svg>
              </div>
              <p class="add-text">추가 등록</p>
            </div>
          </div>
        </div>
        
        <!-- Pagination -->
        <div v-if="totalPages > 1" class="pagination">
          <button 
            class="pagination-btn prev-btn" 
            @click="goToPreviousPage" 
            :disabled="!hasPreviousPage"
            :class="{ disabled: !hasPreviousPage }"
          >
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
              <path d="M15 18L9 12L15 6" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
            </svg>
          </button>
          
          <div class="pagination-info">
            <span class="current-page">{{ currentPage }}</span>
            <span class="separator">/</span>
            <span class="total-pages">{{ totalPages }}</span>
          </div>
          
          <button 
            class="pagination-btn next-btn" 
            @click="goToNextPage" 
            :disabled="!hasNextPage"
            :class="{ disabled: !hasNextPage }"
          >
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
              <path d="M9 18L15 12L9 6" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
            </svg>
          </button>
        </div>
      </div>
    </div>

    <!-- Registration Modal -->
    <div v-if="showModal" class="modal-overlay" @click="closeModal">
      <div class="modal-container" @click.stop>
        <!-- Close Button -->
        <button class="modal-close-btn" @click="closeModal">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
            <path d="M6 6L18 18M6 18L18 6" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
          </svg>
        </button>
        <!-- Left Section - Profile -->
        <div class="modal-left">
          <div class="profile-section">
            <h3 class="profile-title">Profile</h3>
            
            <!-- Profile Image -->
            <div class="profile-image-container">
              <div class="profile-image" @click="selectProfileImage">
                <img v-if="profileImageUrl" :src="profileImageUrl" alt="Profile" />
                <div v-else class="profile-placeholder">
                  <svg width="40" height="40" viewBox="0 0 24 24" fill="none">
                    <path d="M12 12C14.7614 12 17 9.76142 17 7C17 4.23858 14.7614 2 12 2C9.23858 2 7 4.23858 7 7C7 9.76142 9.23858 12 12 12Z" fill="#ccc"/>
                    <path d="M12 14C7.58172 14 4 17.5817 4 22H20C20 17.5817 16.4183 14 12 14Z" fill="#ccc"/>
                  </svg>
                </div>
              </div>
            </div>

            <!-- Name Input -->
            <div class="input-group">
              <label>이름</label>
              <input v-model="childInfo.name" type="text" placeholder="아이 이름을 입력하세요" />
            </div>

            <!-- Age and Gender -->
            <div class="age-gender-container">
              <div class="input-group half">
                <label>나이</label>
                <input v-model="childInfo.age" type="number" placeholder="세" />
              </div>
              <div class="input-group half">
                <label>성별</label>
                <div class="gender-buttons">
                  <button 
                    :class="['gender-btn', { active: childInfo.gender === 'male' }]"
                    @click="childInfo.gender = 'male'"
                  >남</button>
                  <button 
                    :class="['gender-btn', { active: childInfo.gender === 'female' }]"
                    @click="childInfo.gender = 'female'"
                  >여</button>
                </div>
              </div>
            </div>

            <!-- Personality -->
            <div class="input-group">
              <label>성향</label>
              <textarea v-model="childInfo.personality" placeholder="아이의 성향을 입력하세요"></textarea>
            </div>
          </div>
        </div>

        <!-- Right Section - Additional Info -->
        <div class="modal-right">
          <div class="info-section">
            <h3 class="section-title">{{ isEditMode ? '아기 정보 수정하기' : '인형 정보 등록' }}</h3>

                        <!-- Serial Number -->
            <div class="input-group">
              <div class="title-input-row">
                <label class="field-title">시리얼 넘버</label>
                <div class="serial-input-container">
                  <input v-model="deviceInfo.serialNumber" type="text" placeholder="시리얼 넘버를 입력하세요" />
                  <button class="lookup-btn">조회</button>
                </div>
              </div>
            </div>

            <!-- Calling Name -->
            <div class="input-group">
              <div class="title-input-row">
                <label class="field-title">시동어</label>
                <input v-model="deviceInfo.wakeWord" type="text" placeholder="시동어를 입력하세요" />
              </div>
              <p class="description aligned">아이가 인형에게 말을 걸 때 대화를 시작하도록 유도하는<br>'말 걸기 신호어'를 의미합니다.</p>
            </div>

            <!-- Detection Keywords -->
            <div class="input-group">
              <div class="title-input-row">
                <label class="field-title">감지어</label>
                <p class="description inline">감지어는 기본적으로 욕설, 폭력, 우울 등의 카테고리 내에서<br>'쏙닥' 연구팀이 설정한 위험 단어들이 포함되어 있습니다.</p>
              </div>
              
              <div class="keywords-section aligned">
                <label class="sub-label aligned">추가 감지어 등록</label>
                <div class="keyword-input-container">
                  <input v-model="newKeyword" type="text" placeholder="" />
                  <button class="add-keyword-btn" @click="addKeyword">등록</button>
                </div>
                
                <!-- Selected Keywords -->
                <div class="selected-keywords">
                  <span 
                    v-for="(keyword, index) in selectedKeywords" 
                    :key="index" 
                    class="keyword-tag"
                  >
                    {{ keyword }}
                    <button @click="removeKeyword(index)" class="remove-btn">×</button>
                  </span>
                </div>
              </div>

              <p class="keyword-description aligned">
                감지어는 명사형으로 등록하면,<br>
                AI가 형태소를 분석해 해당 단어의 다양한 활용형을 모두 감지할 수 있습니다.<br>
                예) '울음' → '울어', '울었어', '울고' 등
              </p>
            </div>

            <!-- Save Button -->
            <div class="modal-actions">
              <button class="save-button" @click="saveChildInfo">
                {{ isEditMode ? '수정' : '저장' }}
              </button>
            </div>
          </div>
        </div>

        <!-- Hidden file input -->
        <input ref="fileInput" type="file" @change="handleFileSelect" accept="image/*" style="display: none" />
      </div>
    </div>
  </div>
</template>

<script>
import Header from './Header.vue'

export default {
  name: 'ChildInfo',
  components: {
    Header
  },
  data() {
    return {
      // 향후 아기 정보 상태 관리를 위한 데이터
      hasChildInfo: true, // 테스트를 위해 true로 설정
      childrenList: [
        {
          id: 1,
          name: '김싸피',
          profileImage: 'https://via.placeholder.com/150/FFB6C1/FFFFFF?text=김싸피',
          wakeWord: '해피',
          keywords: ['힘듦', '상처']
        },
        {
          id: 2,
          name: '김이진',
          profileImage: 'https://via.placeholder.com/150/87CEEB/FFFFFF?text=김이진',
          wakeWord: '포키',
          keywords: ['엄마', '아빠']
        },
        {
          id: 3,
          name: '김민수',
          profileImage: 'https://via.placeholder.com/150/98FB98/FFFFFF?text=김민수',
          wakeWord: '바니',
          keywords: ['놀이', '친구']
        },
        {
          id: 4,
          name: '김유진',
          profileImage: 'https://via.placeholder.com/150/DDA0DD/FFFFFF?text=김유진',
          wakeWord: '코코',
          keywords: ['학교', '숙제']
        },
        {
          id: 5,
          name: '김하늘',
          profileImage: 'https://via.placeholder.com/150/F0E68C/FFFFFF?text=김하늘',
          wakeWord: '스타',
          keywords: ['꿈', '희망']
        }
      ],
      
      // 모달 관련 데이터
      showModal: false,
      profileImageUrl: '',
      isEditMode: false,
      editingChildId: null,
      showCardMenu: null, // 어떤 카드의 메뉴가 열려있는지 추적
      
      // 아기 정보 폼 데이터
      childInfo: {
        name: '',
        age: '',
        gender: '',
        personality: ''
      },
      
      // 디바이스 정보 폼 데이터
      deviceInfo: {
        serialNumber: '',
        wakeWord: ''
      },
      
      // 관심어 관련 데이터
      newKeyword: '',
      selectedKeywords: ['엄마', '아빠', '밥', '엄마'],
      
      // 페이지네이션 관련 데이터
      currentPage: 1,
      itemsPerPage: 3 // 페이지당 3개씩
    }
  },
  computed: {
    // 현재 페이지에 표시할 아기 리스트
    paginatedChildren() {
      const startIndex = (this.currentPage - 1) * this.itemsPerPage
      const endIndex = startIndex + this.itemsPerPage
      return this.childrenList.slice(startIndex, endIndex)
    },
    // 전체 페이지 수
    totalPages() {
      return Math.ceil(this.childrenList.length / this.itemsPerPage)
    },
    // 이전 페이지 버튼 활성화 여부
    hasPreviousPage() {
      return this.currentPage > 1
    },
    // 다음 페이지 버튼 활성화 여부
    hasNextPage() {
      return this.currentPage < this.totalPages
    },
    // 현재 페이지에 "추가 등록" 카드를 표시할지 여부
    showAddCard() {
      // 마지막 페이지에만 표시하고, 현재 페이지의 아기 수가 3개 미만일 때만 표시
      return this.currentPage === this.totalPages && this.paginatedChildren.length < this.itemsPerPage
    }
  },
  mounted() {
    // 클릭 외부 영역에서 메뉴 닫기
    document.addEventListener('click', this.handleClickOutside)
  },
  beforeUnmount() {
    // 이벤트 리스너 제거
    document.removeEventListener('click', this.handleClickOutside)
  },
  methods: {
    handleClickOutside(event) {
      // 카드 메뉴 외부 클릭 시 메뉴 닫기
      if (!event.target.closest('.card-menu') && !event.target.closest('.card-actions')) {
        this.showCardMenu = null
      }
    },
    handleNavigation(pageIndex) {
      // 비로그인 상태 네비게이션 처리
      console.log('Navigate to page:', pageIndex)
    },
    handlePageNavigation(pageName) {
      // 로그인 상태 페이지 네비게이션 처리
      console.log('Navigate to page:', pageName)
      if (pageName === 'main') {
        // 메인페이지로 이동
        console.log('메인페이지로 이동')
      } else if (pageName === 'dashboard') {
        // 대시보드로 이동
        console.log('대시보드로 이동')
      } else if (pageName === 'childInfo') {
        // 아기 정보 페이지 (현재 페이지)
        console.log('아기 정보 페이지 - 현재 페이지입니다')
      }
    },
    handleLogin() {
      // 로그인 처리
      console.log('Login clicked')
    },
    handleSignup() {
      // 회원가입 처리
      console.log('Signup clicked')
    },
    handleRegister() {
      // 새 아기 등록 버튼 클릭 시 모달 열기
      this.isEditMode = false
      this.editingChildId = null
      this.resetForm()
      this.showModal = true
    },
    goToDashboard(childId) {
      // 대시보드 페이지로 이동 (나중에 구현)
      console.log('대시보드로 이동:', childId)
      // 향후 라우터를 사용해서 대시보드 페이지로 이동
      // this.$router.push({ name: 'Dashboard', params: { childId } })
    },
    toggleCardMenu(childId) {
      // 카드 메뉴 토글
      this.showCardMenu = this.showCardMenu === childId ? null : childId
    },
    editChild(child) {
      // 아기 정보 수정
      this.isEditMode = true
      this.editingChildId = child.id
      
      // 기존 정보로 폼 채우기
      this.childInfo = {
        name: child.name,
        age: child.age || '',
        gender: child.gender || '',
        personality: child.personality || ''
      }
      this.deviceInfo = {
        serialNumber: child.serialNumber || '',
        wakeWord: child.wakeWord
      }
      this.selectedKeywords = [...child.keywords]
      this.profileImageUrl = child.profileImage
      
      // 메뉴 닫고 모달 열기
      this.showCardMenu = null
      this.showModal = true
    },
    deleteChild(childId) {
      // 아기 정보 삭제 확인
      if (confirm('정말로 이 아기 정보를 삭제하시겠습니까?')) {
        this.childrenList = this.childrenList.filter(child => child.id !== childId)
        this.showCardMenu = null
        
        // 모든 아기 정보가 삭제되면 hasChildInfo를 false로 변경
        if (this.childrenList.length === 0) {
          this.hasChildInfo = false
        } else {
          // 삭제 후 현재 페이지에 아이템이 없으면 이전 페이지로 이동
          const maxPage = Math.ceil(this.childrenList.length / this.itemsPerPage)
          if (this.currentPage > maxPage) {
            this.currentPage = maxPage
          }
        }
      }
    },
    // 페이지네이션 메서드들
    goToPreviousPage() {
      if (this.hasPreviousPage) {
        this.currentPage--
        this.showCardMenu = null // 페이지 변경 시 메뉴 닫기
      }
    },
    goToNextPage() {
      if (this.hasNextPage) {
        this.currentPage++
        this.showCardMenu = null // 페이지 변경 시 메뉴 닫기
      }
    },
    goToPage(pageNumber) {
      if (pageNumber >= 1 && pageNumber <= this.totalPages) {
        this.currentPage = pageNumber
        this.showCardMenu = null
      }
    },
    closeModal() {
      // 모달 닫기
      this.showModal = false
      this.resetForm()
    },
    resetForm() {
      // 폼 데이터 초기화
      this.childInfo = {
        name: '',
        age: '',
        gender: '',
        personality: ''
      }
      this.deviceInfo = {
        serialNumber: '',
        wakeWord: ''
      }
      this.profileImageUrl = ''
      this.newKeyword = ''
      this.selectedKeywords = ['엄마', '아빠', '밥', '엄마']
    },
    selectProfileImage() {
      // 프로필 이미지 선택
      this.$refs.fileInput.click()
    },
    handleFileSelect(event) {
      // 파일 선택 처리
      const file = event.target.files[0]
      if (file) {
        const reader = new FileReader()
        reader.onload = (e) => {
          this.profileImageUrl = e.target.result
        }
        reader.readAsDataURL(file)
      }
    },
    addKeyword() {
      // 관심어 추가
      if (this.newKeyword.trim() && !this.selectedKeywords.includes(this.newKeyword.trim())) {
        this.selectedKeywords.push(this.newKeyword.trim())
        this.newKeyword = ''
      }
    },
    removeKeyword(index) {
      // 관심어 제거
      this.selectedKeywords.splice(index, 1)
    },
    saveChildInfo() {
      // 아기 정보 저장
      const childData = {
        ...this.childInfo,
        ...this.deviceInfo,
        profileImage: this.profileImageUrl,
        keywords: this.selectedKeywords
      }
      
      if (this.isEditMode && this.editingChildId) {
        // 기존 아기 정보 수정
        const index = this.childrenList.findIndex(child => child.id === this.editingChildId)
        if (index !== -1) {
          this.childrenList[index] = {
            ...this.childrenList[index],
            ...childData
          }
        }
        alert('아기 정보가 수정되었습니다!')
      } else {
        // 새 아기 정보 추가
        const newChild = {
          id: Date.now(), // 임시 ID 생성
          ...childData
        }
        this.childrenList.push(newChild)
        this.hasChildInfo = true
        
        // 새로 추가된 아기가 있는 페이지로 이동
        const newChildPage = Math.ceil(this.childrenList.length / this.itemsPerPage)
        this.currentPage = newChildPage
        
        alert('아기 정보가 저장되었습니다!')
      }
      
      this.closeModal()
    }
  }
}
</script>

<style scoped>
/* Page Container */
.child-info-page {
  width: 100vw;
  min-height: 100vh;
  background-color: #FEF7F5;
  font-family: 'Pretendard';
  position: fixed;
  top: 0;
  left: 0;
  overflow-y: auto;
}

/* Main Container */
.main-container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 100px 20px 40px 20px;
  display: flex;
  flex-direction: column;
  align-items: center;
  min-height: calc(100vh - 100px);
  justify-content: flex-start;
}

/* Page Title */
.page-title {
  text-align: center;
  margin-bottom: 40px;
}

.page-title h1 {
  font-size: 32px;
  font-weight: 700;
  color: #07294E;
  margin: 0 0 8px 0;
  line-height: 1.2;
}

.title-underline {
  width: 300px;
  height: 2px;
  background-color: #07294E;
  margin: 0 auto;
}

/* Content Section */
.content-section {
  background-color: #FFFEF5;
  border-radius: 24px;
  padding: 40px 60px 16px 60px;
  box-shadow: 0 8px 32px rgba(7, 41, 78, 0.08);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: flex-start;
  max-width: 1780px;
  width: 100%;
  min-height: 480px;
  margin: 0 auto;
}

/* Content Section with Children Grid */
.content-section .children-grid {
  max-width: none;
  width: 100%;
  margin: 0;
}

/* Pagination Styles */
.pagination {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 20px;
  margin-top: 20px;
  padding: 10px 0 5px 0;
}

.pagination-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  background: none;
  color: #07294E;
  border: none;
  border-radius: 50%;
  cursor: pointer;
  transition: all 0.3s ease;
  padding: 0;
}

.pagination-btn:hover:not(.disabled) {
  background-color: rgba(7, 41, 78, 0.1);
  transform: scale(1.1);
  color: #0a3558;
}

.pagination-btn.disabled {
  color: #ccc;
  cursor: not-allowed;
  transform: none;
}

.pagination-info {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 500;
  color: #07294E;
  min-width: 60px;
  justify-content: center;
}

.current-page {
  font-size: 16px;
  color: #07294E;
}

.separator {
  color: #999;
  font-weight: 400;
}

.total-pages {
  color: #666;
}

/* Angel Image */
.angel-image-container {
  margin-bottom: 0px;
}

.angel-image {
  width: 200px;
  height: auto;
  object-fit: contain;
}

/* Message Text */
.message-text {
  font-size: 20px;
  font-weight: 500;
  color: #8B8B8B;
  text-align: center;
  margin-bottom: 20px;
  line-height: 1.4;
}

/* Button Container */
.button-container {
  width: 100%;
  display: flex;
  justify-content: center;
}

/* Register Button */
.register-button {
  background-color: #07294E;
  color: white;
  font-size: 16px;
  font-weight: 500;
  padding: 12px 48px;
  border: none;
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.3s ease;
  box-shadow: 0 4px 16px rgba(7, 41, 78, 0.2);
}

.register-button:hover {
  background-color: #0A3B6B;
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(7, 41, 78, 0.3);
}

.register-button:active {
  transform: translateY(0);
  box-shadow: 0 4px 16px rgba(7, 41, 78, 0.2);
}

/* Responsive Design */
@media (max-width: 768px) {
  .main-container {
    padding: 80px 20px 30px 20px;
    min-height: calc(100vh - 80px);
  }
  
  .page-title {
    margin-bottom: 15px;
  }
  
  .page-title h1 {
    font-size: 32px;
  }
  
  .title-underline {
    width: 280px;
  }
  
  .content-section {
    padding: 40px 30px;
    margin: 0 10px;
    height: calc(100vh - 200px);
    max-height: 600px;
    min-height: 450px;
  }
  
  .content-section .children-grid {
    gap: 20px;
  }
  
  .pagination {
    margin-top: 20px;
    gap: 15px;
  }
  
  .pagination-btn {
    width: 35px;
    height: 35px;
  }
  
  .pagination-info {
    font-size: 16px;
  }
  
  .angel-image {
    width: 200px;
  }
  
  .message-text {
    font-size: 22px;
    margin-bottom: 30px;
  }
  
  .register-button {
    font-size: 18px;
    padding: 10px 40px;
  }
}

@media (max-width: 480px) {
  .main-container {
    padding: 70px 15px 25px 15px;
    min-height: calc(100vh - 70px);
  }
  
  .page-title {
    margin-bottom: 10px;
  }
  
  .page-title h1 {
    font-size: 26px;
  }
  
  .title-underline {
    width: 220px;
  }
  
  .content-section {
    padding: 30px 20px;
    margin: 0 5px;
    height: calc(100vh - 160px);
    max-height: 550px;
    min-height: 400px;
  }
  
  .content-section .children-grid {
    gap: 20px;
  }
  
  .pagination {
    margin-top: 15px;
    gap: 10px;
    flex-direction: column;
  }
  
  .pagination-btn {
    width: 30px;
    height: 30px;
  }
  
  .pagination-info {
    font-size: 14px;
    order: -1;
  }
  
  .angel-image {
    width: 140px;
  }
  
  .message-text {
    font-size: 18px;
    margin-bottom: 25px;
  }
  
  .register-button {
    font-size: 16px;
    padding: 8px 32px;
  }
}

/* Children Grid Styles */
.children-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, 280px);
  gap: 80px;
  width: 100%;
  max-width: 900px;
  margin: 0 auto;
  justify-content: center;
}

.child-card {
  background: #07294E;
  border-radius: 20px;
  padding: 0;
  overflow: hidden;
  box-shadow: 0 8px 24px rgba(7, 41, 78, 0.15);
  transition: transform 0.3s ease, box-shadow 0.3s ease;
  cursor: pointer;
  min-height: 360px;
  width: 280px;
  max-width: 280px;
}

.child-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 12px 32px rgba(7, 41, 78, 0.25);
}

.card-header {
  padding: 20px 20px 0;
  display: flex;
  justify-content: flex-end;
  position: relative;
}

.card-menu {
  display: flex;
  flex-direction: column;
  gap: 4px;
  cursor: pointer;
  padding: 5px;
  transition: all 0.3s ease;
  position: relative;
}

.card-menu:hover {
  background-color: rgba(255, 255, 255, 0.1);
  border-radius: 4px;
}

.card-menu span {
  width: 4px;
  height: 4px;
  background-color: rgba(255, 255, 255, 0.7);
  border-radius: 50%;
  transition: background-color 0.3s ease;
}

.card-menu.active span {
  background-color: white;
}

/* Card Actions Menu */
.card-actions {
  position: absolute;
  top: 45px;
  right: 10px;
  background: rgba(255, 255, 255, 0.95);
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
  padding: 8px;
  display: flex;
  flex-direction: column;
  gap: 4px;
  z-index: 10;
  backdrop-filter: blur(10px);
}

.action-btn {
  padding: 8px 16px;
  border: none;
  border-radius: 4px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.3s ease;
  white-space: nowrap;
  font-family: 'Pretendard';
}

.edit-btn {
  background-color: #07294E;
  color: white;
}

.edit-btn:hover {
  background-color: #0a3558;
  transform: translateY(-1px);
}

.delete-btn {
  background-color: #dc3545;
  color: white;
}

.delete-btn:hover {
  background-color: #c82333;
  transform: translateY(-1px);
}

.card-content {
  padding: 0 30px 30px;
  text-align: center;
  color: white;
  cursor: pointer;
  transition: background-color 0.3s ease;
}

.card-content:hover {
  background-color: rgba(255, 255, 255, 0.05);
}

.child-image-container {
  margin: 15px 0 20px;
  display: flex;
  justify-content: center;
}

.child-image {
  width: 120px;
  height: 120px;
  border-radius: 50%;
  object-fit: cover;
  border: 3px solid rgba(255, 255, 255, 0.2);
}

.child-name {
  font-size: 20px;
  font-weight: 700;
  margin: 0 0 15px 0;
  color: white;
}

.child-info {
  text-align: center;
}

.child-info p {
  margin: 8px 0;
  font-size: 16px;
  color: rgba(255, 255, 255, 0.9);
  line-height: 1.4;
}

.wake-word, .detection-keywords {
  font-weight: 400;
}

/* Add Card Styles */
.add-card {
  background: #F5F5F5;
  border: 2px dashed #ddd;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.3s ease;
}

.add-card:hover {
  border-color: #07294E;
  background: #f8f9fa;
}

.add-card:hover .add-icon svg {
  stroke: #07294E;
}

.add-card-content {
  text-align: center;
  color: #999;
}

.add-icon {
  margin-bottom: 15px;
}

.add-text {
  font-size: 16px;
  font-weight: 500;
  margin: 0;
  color: #999;
}

.add-card:hover .add-text {
  color: #07294E;
}

/* Responsive for Children Grid */
@media (max-width: 768px) {
  .children-grid {
    grid-template-columns: 1fr;
    gap: 15px;
    margin: 0 10px;
  }
  
  .child-card {
    min-height: 280px;
    width: 100%;
    max-width: 350px;
    margin: 0 auto;
  }
  
  .card-content {
    padding: 0 25px 25px;
  }
  
  .child-image {
    width: 80px;
    height: 80px;
  }
  
  .child-name {
    font-size: 18px;
    margin: 0 0 12px 0;
  }
  
  .child-info p {
    font-size: 13px;
  }
  
  .main-container {
    padding: 80px 15px 30px 15px;
  }
  
  .page-title {
    margin-bottom: 30px;
  }
}

/* Modal Styles */
.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  width: 100vw;
  height: 100vh;
  background-color: rgba(0, 0, 0, 0.5);
  display: flex;
  justify-content: center;
  align-items: center;
  z-index: 2000;
  backdrop-filter: blur(4px);
}

.modal-container {
  background: #FFFFFF;
  border-radius: 20px;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.3);
  display: flex;
  max-width: 1000px;
  width: 90%;
  max-height: 90vh;
  overflow: hidden;
  position: relative;
}

.modal-close-btn {
  position: absolute;
  top: 10px;
  right: 10px;
  background: none;
  border: none;
  width: 80px;
  height: 80px;
  padding: 0px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  color: #07294E;
  transition: all 0.3s ease;
  z-index: 10;
}

.modal-close-btn:hover {
  background-color: #f5f5f5;
  color: #333;
}

.modal-close-btn:active {
  transform: scale(0.95);
}

/* Left Section - Profile */
.modal-left {
  background: #FEECE9;
  padding: 40px;
  width: 350px;
  display: flex;
  flex-direction: column;
}

.profile-title {
  font-size: 24px;
  font-weight: 700;
  color: #07294E;
  margin-bottom: 30px;
  text-align: center;
}

.profile-image-container {
  display: flex;
  justify-content: center;
  margin-bottom: 30px;
}

.profile-image {
  width: 120px;
  height: 120px;
  border-radius: 50%;
  overflow: hidden;
  cursor: pointer;
  border: 4px solid #FFFFFF;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.1);
  transition: transform 0.3s ease;
}

.profile-image:hover {
  transform: scale(1.05);
}

.profile-image img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.profile-placeholder {
  width: 100%;
  height: 100%;
  background: #F5F5F5;
  display: flex;
  align-items: center;
  justify-content: center;
}

.input-group {
  margin-bottom: 16px;
}

.input-group.half {
  flex: 1;
}

.input-group.horizontal {
  display: flex;
  align-items: center;
  gap: 8px;
}

.input-group.horizontal label {
  flex-shrink: 0;
  min-width: 100px;
  margin-bottom: 0;
  text-align: left;
}

.horizontal-input {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 10px;
}

.horizontal-input label {
  flex-shrink: 0;
  min-width: 100px;
  margin-bottom: 0;
  text-align: left;
}

.horizontal-input input {
  flex: 1;
}

.input-description {
  margin-left: 100px;
  margin-top: 8px;
}

.input-description .description {
  margin-bottom: 0;
}

.input-group label {
  display: block;
  font-size: 16px;
  font-weight: 600;
  color: #333;
  margin-bottom: 10px;
  text-align: left;
}

.input-group input,
.input-group textarea {
  width: 100%;
  padding: 10px 12px;
  border: 2px solid #E5E5E5;
  border-radius: 8px;
  font-size: 14px;
  font-family: 'Pretendard', -apple-system, BlinkMacSystemFont, sans-serif;
  transition: border-color 0.3s ease;
  box-sizing: border-box;
  height: 40px;
}

.input-group input:focus,
.input-group textarea:focus {
  outline: none;
  border-color: #07294E;
}

.input-group input::placeholder,
.input-group textarea::placeholder {
  font-family: 'Pretendard', -apple-system, BlinkMacSystemFont, sans-serif;
  color: #999;
}

.input-group textarea {
  height: 80px;
  resize: vertical;
}

.age-gender-container {
  display: flex;
  gap: 15px;
}

.gender-buttons {
  display: flex;
  gap: 8px;
}

.gender-btn {
  flex: 1;
  padding: 10px;
  border: 2px solid #E5E5E5;
  border-radius: 8px;
  background: white;
  color: #666;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.3s ease;
}

.gender-btn.active {
  border-color: #07294E;
  background: #07294E;
  color: white;
}

/* Right Section - Additional Info */
.modal-right {
  padding: 40px 0px 20px 0px;
  flex: 1;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.info-section {
  width: 100%;
  max-width: 500px;
  display: flex;
  flex-direction: column;
}

.section-title {
  font-size: 20px;
  font-weight: 700;
  color: #07294E;
  margin-bottom: 25px;
  text-align: left;
}

.description {
  font-size: 12px;
  color: #666;
  line-height: 1.4;
  margin-bottom: 12px;
  text-align: left;
}

.description.inline {
  text-align: left;
  margin-bottom: 0;
  flex: 1;
}

.description.aligned {
  margin-left: 115px;
  text-align: left;
  margin-bottom: 12px;
}

.title-input-row {
  display: flex;
  align-items: center;
  gap: 15px;
  margin-bottom: 8px;
}

.field-title {
  font-size: 16px;
  font-weight: 600;
  color: #333;
  min-width: 100px;
  flex-shrink: 0;
  text-align: left;
  margin: 0;
}

.title-input-row input {
  flex: 1;
}

.title-input-row .description {
  flex: 1;
  margin: 0;
}

.serial-input-container {
  display: flex;
  gap: 8px;
  align-items: center;
  flex: 1;
}

.serial-input-container input {
  flex: 1;
  padding: 10px 12px;
  border: 2px solid #E5E5E5;
  border-radius: 8px;
  font-size: 14px;
  font-family: 'Pretendard', -apple-system, BlinkMacSystemFont, sans-serif;
  height: 40px;
  box-sizing: border-box;
}

.serial-input-container input::placeholder {
  font-family: 'Pretendard', -apple-system, BlinkMacSystemFont, sans-serif;
  color: #999;
}

.lookup-btn {
  background: #E8F4FF;
  color: #07294E;
  border: 1px solid #E5E5E5;
  padding: 0 16px;
  border-radius: 8px;
  font-size: 12px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.3s ease;
  white-space: nowrap;
  height: 40px;
  box-sizing: border-box;
}

.lookup-btn:hover {
  background: #D4EDFF;
  border-color: #07294E;
}

.keywords-section {
  margin: 15px 0;
}

.keywords-section.aligned {
  margin-left: 115px;
}

.sub-label {
  font-size: 14px;
  font-weight: 600;
  color: #333;
  margin-bottom: 8px;
  display: block;
  text-align: left;
}

.sub-label.aligned {
  margin-left: 0;
}

.keyword-input-container {
  display: flex;
  gap: 8px;
  margin-bottom: 15px;
}

.keyword-input-container input {
  flex: 1;
  padding: 10px 12px;
  border: 2px solid #E5E5E5;
  border-radius: 8px;
  font-size: 14px;
  font-family: 'Pretendard', -apple-system, BlinkMacSystemFont, sans-serif;
  height: 40px;
  box-sizing: border-box;
}

.keyword-input-container input::placeholder {
  font-family: 'Pretendard', -apple-system, BlinkMacSystemFont, sans-serif;
  color: #999;
}

.add-keyword-btn {
  background: #07294E;
  color: white;
  padding: 0 20px;
  border: none;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: background-color 0.3s ease;
  height: 40px;
  box-sizing: border-box;
}

.add-keyword-btn:hover {
  background: #0A3B6B;
}

.selected-keywords {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 15px;
  justify-content: flex-start;
}

.keyword-tag {
  background: #FFE8E1;
  color: #07294E;
  padding: 6px 12px;
  border-radius: 20px;
  font-size: 12px;
  font-weight: 500;
  display: flex;
  align-items: center;
  gap: 6px;
}

.remove-btn {
  background: none;
  border: none;
  color: #999;
  cursor: pointer;
  font-size: 16px;
  padding: 0;
  width: 16px;
  height: 16px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
}

.remove-btn:hover {
  background: #ddd;
  color: #666;
}

.keyword-description {
  font-size: 11px;
  color: #999;
  line-height: 1.4;
  margin-top: 8px;
  text-align: left;
}

.keyword-description.aligned {
  margin-left: 115px;
  margin-top: 12px;
}

.modal-actions {
  margin-top: 30px;
  display: flex;
  justify-content: center;
}

.save-button {
  background: #07294E;
  color: white;
  padding: 14px 40px;
  border: none;
  border-radius: 10px;
  font-size: 16px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s ease;
  box-shadow: 0 4px 16px rgba(7, 41, 78, 0.2);
}

.save-button:hover {
  background: #0A3B6B;
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(7, 41, 78, 0.3);
}

/* Responsive Modal */
@media (max-width: 768px) {
  .modal-container {
    flex-direction: column;
    width: 95%;
    max-height: 95vh;
  }
  
  .modal-left {
    width: 100%;
    padding: 30px 20px;
  }
  
  .modal-right {
    padding: 30px 20px;
  }
  
  .age-gender-container {
    flex-direction: column;
    gap: 10px;
  }
}
</style>