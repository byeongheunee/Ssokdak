<template>
  <div class="child-info-page">
    <!-- Header Component -->
    <Header :isLoggedIn="true" @navigate="handleNavigation" @navigateToPage="handlePageNavigation" @login="handleLogin" @signup="handleSignup" @logout="handleLogout" />
    
    <!-- Main Content -->
    <div class="main-container">
      <!-- Page Title -->
      <div class="page-title">
        <h1>안녕하세요, 부모님!</h1>
        <div class="title-underline"></div>
      </div>
      
      <!-- Loading State -->
      <div v-if="isLoading" class="loading-container">
        <div class="loading-spinner"></div>
        <p>자녀 정보를 불러오는 중...</p>
      </div>
      
      <!-- Content Section - No Children -->
      <div v-else-if="!hasChildInfo" class="content-section">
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
            :key="child.childId" 
            class="child-card"
          >
            <div class="card-header">
              <div class="card-menu" :class="{ active: showCardMenu === child.childId }" @click.stop="toggleCardMenu(child.childId)">
                <span></span>
                <span></span>
                <span></span>
              </div>
              
              <!-- 수정/삭제 메뉴 -->
              <div v-if="showCardMenu === child.childId" class="card-actions" @click.stop>
                <button class="action-btn edit-btn" @click="editChild(child)">수정</button>
                <button class="action-btn delete-btn" @click="deleteChild(child.childId)">삭제</button>
              </div>
            </div>
            
            <div class="card-content" @click="goToDashboard(child.childId)">
              <!-- Child Profile Image -->
              <div class="child-image-container">
                <img :src="childImageUrl(child)" :alt="child.childName" class="child-image" />
              </div>
              
              <!-- Child Name -->
              <h3 class="child-name">{{ child.childName }}</h3>
              
              <!-- Child Info -->
              <div class="child-info">
                <p class="wake-word">시동어 : {{ child.wakeWord }}</p>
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
              <div 
                class="profile-image" 
                :class="{ 'disabled': isEditMode }" 
                @click="!isEditMode && selectProfileImage()"
                title="아기 프로필 사진 선택"
              >
                <img v-if="profileImageUrl" :src="profileImageUrl" alt="Profile" />
                <div v-else class="profile-placeholder">
                  <svg width="40" height="40" viewBox="0 0 24 24" fill="none">
                    <path d="M12 12C14.7614 12 17 9.76142 17 7C17 4.23858 14.7614 2 12 2C9.23858 2 7 4.23858 7 7C7 9.76142 9.23858 12 12 12Z" fill="#ccc"/>
                    <path d="M12 14C7.58172 14 4 17.5817 4 22H20C20 17.5817 16.4183 14 12 14Z" fill="#ccc"/>
                  </svg>
                </div>
              </div>
            </div>
            <p v-if="isEditMode" class="description" style="text-align:center; margin-top:6px;">
              현재 화면에서는 이미지 변경이 지원되지 않습니다.
            </p>

            <!-- Name Input -->
            <div class="input-group">
              <label>이름</label>
              <input v-model="childInfo.childName" type="text" placeholder="아이 이름을 입력하세요" />
            </div>

            <!-- Age and Gender -->
            <div class="age-gender-container">
              <div class="input-group half">
                <label>생년월일</label>
                <input v-model="childInfo.birth" type="date" />
              </div>
              <div class="input-group half">
                <label>성별</label>
                <div class="gender-buttons">
                  <button 
                    :class="['gender-btn', { active: childInfo.gender === 'MALE' }]"
                    @click="childInfo.gender = 'MALE'"
                  >남</button>
                  <button 
                    :class="['gender-btn', { active: childInfo.gender === 'FEMALE' }]"
                    @click="childInfo.gender = 'FEMALE'"
                  >여</button>
                </div>
              </div>
            </div>

            <!-- Personality -->
            <div class="input-group">
              <label>성향</label>
              <textarea v-model="childInfo.descriptions" placeholder="아이의 성향을 입력하세요"></textarea>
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
                  <input v-model="deviceInfo.deviceSerialNumber" type="text" placeholder="시리얼 넘버를 입력하세요" />
                  <button class="lookup-btn">조회</button>
                </div>
              </div>
            </div>

            <!-- Wake Word -->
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
                    {{ keyword.word }}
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
              <button class="save-button" @click="saveChildInfo" :disabled="isSaving">
                {{ isSaving ? '저장 중...' : (isEditMode ? '수정' : '저장') }}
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
import { getChildren, createChild, updateChild, deleteChild, addDetectWord, getDetectWords, getChildDetail, getChildDescriptions, getChildProfileImage, deleteDetectWord  } from '../api/user'

export default {
  name: 'ChildInfo',
  components: {
    Header
  },
  data() {
    return {
      // 자녀 정보 상태
      hasChildInfo: false,
      childrenList: [],
      isLoading: true,
      
      // 모달 관련 데이터
      showModal: false,
      profileImageUrl: '',
      profileImageFile: null, // 파일은 여기에
      isEditMode: false,
      editingChildId: null,
      showCardMenu: null,
      isSaving: false,
      
      // 아기 정보 폼 데이터
      childInfo: {
        childName: '',
        birth: '',
        gender: '',
        descriptions: ''
      },
      
      // 디바이스 정보 폼 데이터
      deviceInfo: {
        deviceSerialNumber: '',
        wakeWord: ''
      },
      
      // 감지어 관련 데이터
      newKeyword: '',
      selectedKeywords: [],
      detectWordObjects: [],
      
      // 페이지네이션 관련 데이터
      currentPage: 1,
      itemsPerPage: 3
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
      const basePages = Math.ceil(this.childrenList.length / this.itemsPerPage)
      // 자녀 수가 itemsPerPage의 배수일 때 추가 페이지를 생성하여 "추가 등록" 카드가 항상 보이도록 함
      if (this.childrenList.length > 0 && this.childrenList.length % this.itemsPerPage === 0) {
        return basePages + 1
      }
      return basePages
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
      return this.currentPage === this.totalPages && this.paginatedChildren.length < this.itemsPerPage
    }
  },
  async mounted() {
    // 클릭 외부 영역에서 메뉴 닫기
    document.addEventListener('click', this.handleClickOutside)
    
    // 자녀 정보 로드
    await this.loadChildren()
  },
  beforeUnmount() {
    // 이벤트 리스너 제거
    document.removeEventListener('click', this.handleClickOutside)
  },
  methods: {
    // 디버그: FormData 필드/값 출력
    logFormData(formData, label = 'FormData payload') {
      try {
        console.group(label)
        for (const [key, value] of formData.entries()) {
          if (value instanceof File) {
            console.log(`${key}: [File] name=${value.name}, type=${value.type}, size=${value.size} bytes`)
          } else {
            console.log(`${key}:`, value)
          }
        }
        console.groupEnd()
      } catch (e) {
        console.warn('FormData 로깅 중 오류:', e)
      }
    },
    // 안전하게 FormData에 필드 추가
    appendIfPresent(fd, key, value) {
      if (value === undefined || value === null) return 0
      const str = String(value).trim()
      if (str === '') return 0
      fd.append(key, str)
      return 1
    },
    // 자녀 목록 로드
    async loadChildren() {
      try {
        this.isLoading = true
        const response = await getChildren()
        console.log('자녀 목록 로드 성공:', response.data)
        
        this.childrenList = response.data
        this.hasChildInfo = this.childrenList.length > 0
        
        // 각 자녀의 감지어 로드
        for (let child of this.childrenList) {
          try {
            const detectWordsResponse = await getDetectWords(child.childId)
            child.detectWords = detectWordsResponse.data.map(word => ({
              word: word.word,
              detectWordId: word.detectWordId
            }));
          } catch (error) {
            console.error('감지어 로드 실패:', error)
            child.detectWords = []
          }
        }
      } catch (error) {
        console.error('자녀 목록 로드 실패:', error)
        this.childrenList = []
        this.hasChildInfo = false
      } finally {
        this.isLoading = false
      }
    },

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
      console.log('ChildInfo에서 네비게이션 요청:', pageName)
      this.$emit('navigateToPage', pageName)
    },
    handleLogin() {
      // 로그인 처리
      console.log('Login clicked')
    },
    handleSignup() {
      // 회원가입 처리
      console.log('Signup clicked')
    },
    handleLogout() {
      // 로그아웃 처리
      this.$emit('logout')
    },
    handleRegister() {
      // 새 아기 등록 버튼 클릭 시 모달 열기
      this.isEditMode = false
      this.editingChildId = null
      this.resetForm()
      this.showModal = true
    },
    goToDashboard(childId) {
      // 아기 카드 클릭 시 대시보드로 이동 (헤더 네비게이션 없음)
      console.log('대시보드로 이동:', childId)
      this.$emit('navigate-to-page', 'dashboard', { childId })
    },
    toggleCardMenu(childId) {
      // 카드 메뉴 토글
      this.showCardMenu = this.showCardMenu === childId ? null : childId
    },
    async editChild(child) {
      // 아기 정보 수정
      this.isEditMode = true
      this.editingChildId = child.childId
      if (this.editingChildId === undefined || this.editingChildId === null) {
        console.warn('[ChildInfo] editChild called with invalid childId:', child.childId)
        alert('잘못된 아기 정보입니다. 다시 시도해주세요.')
        return
      }
      
      try {
        // 백엔드에서 상세 정보 가져오기
        const [childDetailResponse, detectWordsResponse, descriptionsResponse, profileImageResponse] = await Promise.all([
          getChildDetail(child.childId),
          getDetectWords(child.childId),
          getChildDescriptions(child.childId),
          getChildProfileImage(child.childId)
        ])
        
        const childDetail = childDetailResponse.data
        const detectWords = detectWordsResponse.data
        const descriptions = descriptionsResponse.data
        
        // Blob을 미리보기 URL로 변환
        if (profileImageResponse?.data) {
          const blobUrl = URL.createObjectURL(profileImageResponse.data)
          this.profileImageUrl = blobUrl
        } else {
          // blob 응답이 없으면 경로 문자열을 안전하게 절대 URL로 변환
          const path = childDetail?.profileImagePath
          if (path) {
            // 이미 절대 URL이면 그대로
            if (/^https?:\/\//i.test(path)) {
              this.profileImageUrl = path
            } else {
              // API 경로인지 확인 (/api/children/{id}/profile-image)
              if (path.startsWith('/api/children/') && path.endsWith('/profile-image')) {
                // API 경로를 실제 이미지 경로로 변환
                const childId = path.match(/\/api\/children\/(\d+)\/profile-image/)?.[1]
                if (childId) {
                  this.profileImageUrl = `/images/child/${childId}.jpg`
                } else {
                  this.profileImageUrl = path
                }
              } else {
                // base: .env 없으면 현재 도메인 사용
                const base =
                  import.meta.env.VITE_API_BASE_URL?.trim() ||
                  (typeof window !== 'undefined' ? window.location.origin : '')
                
                if (base) {
                  try {
                    this.profileImageUrl = new URL(path, base).href
                  } catch (e) {
                    console.warn('URL 조합 실패, 원본 경로 사용:', path, e)
                    this.profileImageUrl = path
                  }
                } else {
                  this.profileImageUrl = path
                }
              }
            }
          } else {
            this.profileImageUrl = ''
          }
        }
        
        // 기존 정보로 폼 채우기
        this.childInfo = {
          childName: childDetail.childName,
          birth: childDetail.birth || '',
          gender: childDetail.gender === 'M' ? 'MALE' : (childDetail.gender === 'F' ? 'FEMALE' : (childDetail.gender || '')),
          descriptions: descriptions.length > 0 ? descriptions[0].content : ''
        }
        this.deviceInfo = {
          deviceSerialNumber: childDetail.deviceSerialNumber || '',
          wakeWord: childDetail.wakeWord
        }
        this.detectWordObjects = Array.isArray(detectWords) ? detectWords : [] // 전체 객체 저장, 배열이 아닐 경우 빈 배열로 초기화
        this.selectedKeywords = (Array.isArray(detectWords) ? detectWords : []).map(word => ({
          word: word.word,
          detectWordId: word.detectWordId
        }));
        
        // 메뉴 닫고 모달 열기
        this.showCardMenu = null
        this.showModal = true
      } catch (error) {
        console.error('아기 상세 정보 로드 실패:', error)
        alert('아기 정보를 불러오는데 실패했습니다.')
        this.showCardMenu = null
      }
    },
    async deleteChild(childId) {
      // 아기 정보 삭제 확인
      if (confirm('정말로 이 아기 정보를 삭제하시겠습니까?')) {
        try {
          // 0) 성향 존재 시 삭제 중단 (백엔드에 성향 삭제 API 부재 → FK 충돌 예방)
          try {
            const descRes = await getChildDescriptions(childId)
            const descriptions = Array.isArray(descRes?.data) ? descRes.data : []
            if (descriptions.length > 0) {
              alert('삭제할 수 없습니다. 자녀 성향 데이터가 존재합니다.\n성향 삭제 기능이 준비되면 다시 시도해주세요.')
              return
            }
          } catch (e) {
            console.warn('성향 조회 중 오류(무시):', e)
          }

          // 1) 사전 정리: 감지어가 있으면 먼저 삭제 (백엔드 FK 충돌 방지)
          try {
            const dwRes = await getDetectWords(childId)
            const detectWords = Array.isArray(dwRes?.data) ? dwRes.data : []
            if (detectWords.length > 0) {
              await Promise.allSettled(
                detectWords
                  .filter(dw => dw?.detectWordId)
                  .map(dw => deleteDetectWord(childId, dw.detectWordId))
              )
            }
          } catch (e) {
            console.warn('감지어 사전 삭제 중 오류(무시):', e)
          }

          // 2) 자녀 삭제
          await deleteChild(childId)
          this.childrenList = this.childrenList.filter(child => child.childId !== childId)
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
          alert('아기 정보가 삭제되었습니다!')
        } catch (error) {
          console.error('아기 정보 삭제 실패:', error)
          alert('아기 정보 삭제에 실패했습니다.')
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
      
      // Object URL 정리 (메모리 누수 방지)
      if (this.profileImageUrl && this.profileImageUrl.startsWith('blob:')) {
        URL.revokeObjectURL(this.profileImageUrl)
      }
      
      this.resetForm()
    },
    resetForm() {
      // Object URL 정리 (메모리 누수 방지)
      if (this.profileImageUrl && this.profileImageUrl.startsWith('blob:')) {
        URL.revokeObjectURL(this.profileImageUrl)
      }
      
      // 폼 데이터 초기화
      this.childInfo = {
        childName: '',
        birth: '',
        gender: '',
        descriptions: ''
      }
      this.deviceInfo = {
        deviceSerialNumber: '',
        wakeWord: ''
      }
      this.profileImageUrl = ''
      this.profileImageFile = null
      this.newKeyword = ''
      this.selectedKeywords = []
      this.detectWordObjects = []
    },
    selectProfileImage() {
      // 프로필 이미지 선택
      this.$refs.fileInput.click()
    },
    handleFileSelect(event) {
      // 파일 선택 처리
      const file = event.target.files[0]
      if (!file) return
      
      // 등록일 때만 의미 있음 (수정은 무시)
      this.profileImageFile = file
      const reader = new FileReader()
      reader.onload = (e) => {
        this.profileImageUrl = e.target.result
      }
      reader.readAsDataURL(file)
    },
    childImageUrl(child) {
      const path = child?.profileImagePath
      if (!path) {
        return `https://via.placeholder.com/150/FFB6C1/FFFFFF?text=${encodeURIComponent(child?.childName || 'Baby')}`
      }

      // 이미 절대 URL이면 그대로
      if (/^https?:\/\//i.test(path)) return path

      // API 경로인지 확인 (/api/children/{id}/profile-image)
      if (path.startsWith('/api/children/') && path.endsWith('/profile-image')) {
        // API 경로를 실제 이미지 경로로 변환
        const childId = path.match(/\/api\/children\/(\d+)\/profile-image/)?.[1]
        if (childId) {
          return `/images/child/${childId}.jpg`
        }
      }

      // base: .env 없으면 현재 도메인 사용(개발 프록시도 커버)
      const base =
        import.meta.env.VITE_API_BASE_URL?.trim() ||
        (typeof window !== 'undefined' ? window.location.origin : '')

      // base가 비어있어도 상대 경로 반환(프록시가 있으면 동작)
      if (!base) return path

      try {
        return new URL(path, base).href
      } catch (e) {
        console.warn('URL 조합 실패, 원본 경로 사용:', path, e)
        return path
      }
    },
    async addKeyword() {
      if (!this.newKeyword.trim()) {
        alert('감지어를 입력해주세요.');
        return;
      }
      
      if (this.selectedKeywords.some(kw => kw.word === this.newKeyword.trim())) {
        alert('이미 등록된 감지어입니다.');
        return;
      }
      
      // 수정 모드가 아니면 로컬에만 추가 (저장 시 함께 전송)
      if (!this.isEditMode || !this.editingChildId) {
        const newKeyword = {
          word: this.newKeyword.trim(),
          detectWordId: null // 아직 저장되지 않음
        };
        
        this.selectedKeywords.push(newKeyword);
        this.detectWordObjects.push(newKeyword);
        this.newKeyword = '';
        
        console.log('로컬에 감지어 추가됨:', newKeyword);
        return;
      }
      
      // 수정 모드에서만 API 호출
      try {
        console.log('감지어 등록 API 호출:', this.editingChildId, this.newKeyword.trim());
        
        // API 호출
        const response = await addDetectWord(this.editingChildId, this.newKeyword.trim());
        
        console.log('API 응답:', response.data);
        
        // API 응답 데이터(추가된 감지어 객체)를 로컬 배열에 추가
        const addedKeyword = response.data; // 응답이 단일 객체라고 가정
        
        // 응답 구조 확인 및 안전한 접근
        const newKeyword = {
          word: this.newKeyword.trim(), // 사용자가 입력한 키워드를 그대로 사용
          detectWordId: addedKeyword.detectWordId || addedKeyword.id || addedKeyword.detectWordId
        };
        
        console.log('추가할 키워드:', newKeyword);
        
        this.selectedKeywords.push(newKeyword);
        
        // detectWordObjects 배열에도 추가
        this.detectWordObjects.push(addedKeyword);
        
        // 입력 필드 초기화
        this.newKeyword = '';
        
      } catch (error) {
        console.error('감지어 등록 실패:', error);
        let errorMessage = '감지어 등록에 실패했습니다.';
        
        if (error.response?.data?.message) {
          errorMessage = error.response.data.message;
        } else if (error.response?.status === 400) {
          errorMessage = '잘못된 감지어입니다.';
        } else if (error.response?.status === 409) {
          errorMessage = '이미 등록된 감지어입니다.';
        }
        
        alert(errorMessage);
      }
    },
    async removeKeyword(index) {
      // 관심어 제거
      const keywordToRemove = this.selectedKeywords[index]
      
      // detectWordObjects가 undefined인 경우를 방지
      if (!this.detectWordObjects || !Array.isArray(this.detectWordObjects)) {
        this.detectWordObjects = []
      }
      
      // keywordToRemove가 객체인지 문자열인지 확인
      const keywordWord = typeof keywordToRemove === 'object' ? keywordToRemove.word : keywordToRemove
      
      // detectWordObjects에서 해당 키워드 찾기
      const detectWordObject = this.detectWordObjects.find(obj => obj.word === keywordWord)
      
      if (detectWordObject && detectWordObject.detectWordId) {
        try {
          if (confirm('정말로 이 감지어를 삭제하시겠습니까?')) {
            // API 호출하여 감지어 삭제
            await deleteDetectWord(this.editingChildId, detectWordObject.detectWordId)
            
            // 성공 시 로컬 배열에서 제거
            this.selectedKeywords.splice(index, 1)
            this.detectWordObjects = this.detectWordObjects.filter(obj => obj.detectWordId !== detectWordObject.detectWordId)
            alert('감지어가 삭제되었습니다.')
          }
        } catch (error) {
          console.error('감지어 삭제 실패:', error)
          alert('감지어 삭제에 실패했습니다.')
        }
      } else {
        // detectWordId가 없는 경우 (새로 추가된 키워드 등) 로컬에서만 제거
        if (confirm('정말로 이 감지어를 삭제하시겠습니까?')) {
          this.selectedKeywords.splice(index, 1)
          this.detectWordObjects = this.detectWordObjects.filter(obj => obj.word !== keywordWord)
          alert('감지어가 삭제되었습니다.')
        }
      }
    },
    async saveChildInfo() {
      // 필수 필드 검증
      if (!this.childInfo.childName.trim()) {
        alert('아이 이름을 입력해주세요.')
        return
      }
      
      if (!this.deviceInfo.wakeWord.trim()) {
        alert('시동어를 입력해주세요.')
        return
      }
      
      // 아기 정보 저장
      this.isSaving = true
      try {
        if (this.isEditMode && this.editingChildId) {
          // 수정 모드: JSON 형태로 전송 (파일 제외)
          const updateData = {
            childName: this.childInfo.childName.trim(),
            wakeWord: this.deviceInfo.wakeWord.trim()
          }
          
          // 선택 필드만 값 있을 때 추가
          if (this.childInfo.birth) updateData.birth = this.childInfo.birth
          if (this.childInfo.gender) {
            updateData.gender = this.childInfo.gender === 'MALE' ? 'M' : (this.childInfo.gender === 'FEMALE' ? 'F' : this.childInfo.gender)
          }
          if (this.deviceInfo.deviceSerialNumber && this.deviceInfo.deviceSerialNumber.trim()) {
            updateData.deviceSerialNumber = this.deviceInfo.deviceSerialNumber.trim()
          }
          if (this.childInfo.descriptions && String(this.childInfo.descriptions).trim()) {
            // descriptions는 배열 형태로 전송
            updateData.descriptions = [String(this.childInfo.descriptions).trim()]
          }
          
          console.log('PUT /api/children payload:', updateData)
          
          await updateChild(this.editingChildId, updateData)
          await this.loadChildren()
          alert('아기 정보가 수정되었습니다!')
          
        } else {
          // 등록 모드: 서버가 @ModelAttribute를 사용하므로 항상 multipart/form-data 로 전송
          if (true) {
            // 파일이 있는 경우: FormData 사용
            const fd = new FormData()
            
            // 필수 필드 (백엔드 바인딩 호환을 위해 snake_case도 함께 추가)
            fd.append('childName', this.childInfo.childName.trim())
            fd.append('child_name', this.childInfo.childName.trim())
            fd.append('wakeWord', this.deviceInfo.wakeWord.trim())
            
            // 선택 필드
            if (this.childInfo.birth) fd.append('birth', this.childInfo.birth)
            if (this.childInfo.gender) {
              const genderCode = this.childInfo.gender === 'MALE' ? 'M' : (this.childInfo.gender === 'FEMALE' ? 'F' : this.childInfo.gender)
              fd.append('gender', genderCode)
            }
            if (this.deviceInfo.deviceSerialNumber && this.deviceInfo.deviceSerialNumber.trim()) {
              fd.append('deviceSerialNumber', this.deviceInfo.deviceSerialNumber.trim())
            }
            if (this.childInfo.descriptions && String(this.childInfo.descriptions).trim()) {
              fd.append('descriptions', String(this.childInfo.descriptions).trim())
            }
            
            // 파일 유효성 검사 및 추가(있을 때만)
            if (this.profileImageFile) {
              const allowed = ['image/jpeg', 'image/png', 'image/webp']
              if (!allowed.includes(this.profileImageFile.type)) {
                alert('이미지는 JPG, PNG, WEBP 형식만 업로드 가능합니다.')
                return
              }
              if (this.profileImageFile.size > 5 * 1024 * 1024) {
                alert('이미지 크기는 5MB 이하만 업로드 가능합니다.')
                return
              }
              fd.append('file', this.profileImageFile)
            }
            
            this.logFormData(fd, 'POST /api/children FormData payload')
            const res = await createChild(fd)
            const newChildId = res?.data?.childId || res?.data?.id
            
            // 등록 후 감지어 추가
            if (newChildId && Array.isArray(this.selectedKeywords) && this.selectedKeywords.length > 0) {
              for (const kw of this.selectedKeywords) {
                const word = typeof kw === 'string' ? kw : kw?.word
                if (word && String(word).trim()) {
                  try { 
                    await addDetectWord(newChildId, String(word).trim()) 
                  } catch (e) { 
                    console.error('감지어 추가 실패:', word, e) 
                  }
                }
              }
            }
          }
          
          await this.loadChildren()
          this.hasChildInfo = true
          alert('아기 정보가 저장되었습니다!')
        }
        
        this.closeModal()
        
      } catch (error) {
        console.error('아기 정보 저장 실패:', error)
        console.error('에러 응답:', error.response?.data)
        console.error('에러 상태:', error.response?.status)
        
        let errorMessage = '아기 정보 저장에 실패했습니다.'
        
        if (error.response?.data?.message) {
          errorMessage = error.response.data.message
        } else if (error.response?.status === 400) {
          errorMessage = '입력 정보를 확인해주세요.'
        } else if (error.response?.status === 409) {
          errorMessage = '이미 등록된 시동어입니다.'
        } else if (error.response?.status === 500) {
          errorMessage = '서버 오류가 발생했습니다. 잠시 후 다시 시도해주세요.'
        }
        
        alert(errorMessage)
      } finally {
        this.isSaving = false
      }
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

.profile-image.disabled {
  cursor: not-allowed;
  opacity: 0.7;
}

.profile-image.disabled:hover {
  transform: none;
}

.profile-image.disabled {
  cursor: not-allowed;
  opacity: 0.7;
}

.profile-image.disabled:hover {
  transform: none;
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

.save-button:disabled {
  background: #cccccc;
  cursor: not-allowed;
  transform: none;
  box-shadow: none;
}

/* Loading Spinner */
.loading-container {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 100px 20px;
  text-align: center;
}

.loading-spinner {
  width: 50px;
  height: 50px;
  border: 4px solid #f3f3f3;
  border-top: 4px solid #07294E;
  border-radius: 50%;
  animation: spin 1s linear infinite;
  margin-bottom: 20px;
}

@keyframes spin {
  0% { transform: rotate(0deg); }
  100% { transform: rotate(360deg); }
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